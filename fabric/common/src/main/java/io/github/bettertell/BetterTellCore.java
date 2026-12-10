package io.github.bettertell;

import io.github.bettertell.chat.Conversation;
import io.github.bettertell.chat.ConversationManager;
import io.github.bettertell.chat.Whisper;
import io.github.bettertell.chat.WhisperDetector;
import io.github.bettertell.gui.Canvas;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/** Version-independent behaviour of the mod; each version's client entrypoint forwards events here. */
public final class BetterTellCore {
	public static final String MOD_ID = "bettertell";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static boolean openRequested;
	private static String openTarget;

	private BetterTellCore() {
	}

	/** Asks for the window to open on the next tick (after the chat screen that ran a command has closed). */
	public static void requestOpen(String playerName) {
		openRequested = true;
		openTarget = playerName;
	}

	/**
	 * Returns true once per request, then {@link #openTarget()} says which conversation to show (null for the last one).
	 */
	public static boolean consumeOpenRequest() {
		boolean requested = openRequested;
		openRequested = false;
		return requested;
	}

	public static String openTarget() {
		String target = openTarget;
		openTarget = null;
		return target;
	}

	public static void onJoin(String serverKey) {
		ConversationManager.get().setServer(serverKey);
	}

	/** Every client tick: writes history changes to disk a moment after they happen. */
	public static void tick() {
		ConversationManager.get().tick();
	}

	/** Saves right away, e.g. when leaving a server or closing the game. */
	public static void saveNow() {
		ConversationManager.get().saveNow();
	}

	/**
	 * The unread counter in the top-left corner of the screen, while the window is closed.
	 *
	 * @param windowOpen whether the message window is on screen
	 */
	public static void renderHud(Canvas g, Font font, boolean windowOpen) {
		if (windowOpen || !BetterTellConfig.get().hudCounter) {
			return;
		}
		int unread = ConversationManager.get().totalUnread();
		if (unread <= 0) {
			return;
		}
		Component text = Lang.tr("bettertell.hud", unread > 99 ? "99+" : String.valueOf(unread));
		int w = font.width(text) + 8;
		g.fill(3, 3, 3 + w, 17, 0xC0000000);
		g.outline(3, 3, w, 14, 0xFFAA8800);
		g.text(text, 7, 6, 0xFFFFDD55, true);
	}

	/**
	 * A system message. Either a whisper (plugin servers send them this way), or the server refusing a
	 * message we just sent from the window: that one gets marked as not delivered. Returns whether the
	 * message should still show in the normal chat.
	 */
	public static boolean handleGame(Component message) {
		Optional<Whisper> whisper = WhisperDetector.fromGame(message);
		if (whisper.isEmpty() && WhisperDetector.isDeliveryFailure(message)) {
			String reason = message.getString().strip();
			int newline = reason.indexOf('\n');
			if (newline > 0) {
				reason = reason.substring(0, newline);
			}
			if (reason.length() > 150) {
				reason = reason.substring(0, 150) + "…";
			}
			ConversationManager.get().refuseLatestPending(reason);
			return true;
		}
		return handle(whisper);
	}

	/** Records a detected whisper. Returns whether the message should still show in the normal chat. */
	public static boolean handle(Optional<Whisper> detected) {
		if (detected.isEmpty()) {
			return true;
		}
		Whisper whisper = detected.get();
		Platform platform = Platform.get();
		BetterTellConfig config = BetterTellConfig.get();

		// A blocked player's whispers disappear: not recorded, no alert, not even in the normal chat.
		if (!whisper.outgoing() && ConversationManager.get().isBlocked(whisper.player())) {
			return false;
		}

		boolean viewing = platform.isViewing(whisper.player());
		Conversation conversation = ConversationManager.get().receive(whisper, !viewing);

		if (!whisper.outgoing() && !viewing && !conversation.muted()) {
			if (config.toasts) {
				platform.showToast(conversation.playerName(), whisper.text());
			}
			if (config.sound) {
				platform.playMessageSound();
			}
		}
		return !config.hideInChat;
	}
}
