package io.github.bettertell;

import io.github.bettertell.chat.Conversation;
import io.github.bettertell.chat.ConversationManager;
import io.github.bettertell.chat.Whisper;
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

	/** Records a detected whisper. Returns whether the message should still show in the normal chat. */
	public static boolean handle(Optional<Whisper> detected) {
		if (detected.isEmpty()) {
			return true;
		}
		Whisper whisper = detected.get();
		Platform platform = Platform.get();
		BetterTellConfig config = BetterTellConfig.get();

		boolean viewing = platform.isViewing(whisper.player());
		Conversation conversation = ConversationManager.get().receive(whisper, !viewing);

		if (!whisper.outgoing() && !viewing) {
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
