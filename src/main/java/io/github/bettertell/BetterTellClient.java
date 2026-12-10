package io.github.bettertell;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.bettertell.chat.Conversation;
import io.github.bettertell.chat.ConversationManager;
import io.github.bettertell.chat.Whisper;
import io.github.bettertell.chat.WhisperDetector;
import io.github.bettertell.gui.WhisperScreen;
import io.github.bettertell.gui.WhisperToast;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.sounds.SoundEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public final class BetterTellClient implements ClientModInitializer {
	public static final String MOD_ID = "bettertell";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyMapping openKey;
	private static boolean openRequested;
	private static String openTarget;

	@Override
	public void onInitializeClient() {
		BetterTellConfig.get();

		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.bettertell.open", InputConstants.KEY_U, KeyMapping.Category.MULTIPLAYER));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (openKey.consumeClick()) {
				requestOpen(null);
			}
			if (openRequested && mc.player != null) {
				openRequested = false;
				mc.gui.setScreen(new WhisperScreen(openTarget));
				openTarget = null;
			}
		});

		ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, timestamp) ->
			handle(WhisperDetector.fromChat(message, signed, sender, params)));
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
			overlay || handle(WhisperDetector.fromGame(message)));

		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
			ServerData server = handler.getServerData();
			ConversationManager.get().setServer(server != null ? server.ip : "singleplayer");
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
			literal("bettertell")
				.executes(ctx -> {
					requestOpen(null);
					return 1;
				})
				.then(argument("player", StringArgumentType.word())
					.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(onlineNames(), builder))
					.executes(ctx -> {
						requestOpen(StringArgumentType.getString(ctx, "player"));
						return 1;
					}))));

		LOGGER.info("BetterTell ready");
	}

	/** Opens the window on the next tick, after the chat screen that ran the command has closed. */
	public static void requestOpen(String playerName) {
		openRequested = true;
		openTarget = playerName;
	}

	/** Records a whisper. Returns whether the message should still show in the normal chat. */
	private static boolean handle(Optional<Whisper> detected) {
		if (detected.isEmpty()) {
			return true;
		}
		Whisper whisper = detected.get();
		Minecraft mc = Minecraft.getInstance();
		BetterTellConfig config = BetterTellConfig.get();

		boolean viewing = mc.gui.screen() instanceof WhisperScreen screen && screen.isShowing(whisper.player());
		Conversation conversation = ConversationManager.get().receive(whisper, !viewing);

		if (!whisper.outgoing() && !viewing) {
			if (config.toasts) {
				WhisperToast.show(mc.gui.toastManager(), conversation.playerName(), whisper.text());
			}
			if (config.sound) {
				mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.8f));
			}
		}
		return !config.hideInChat;
	}

	private static List<String> onlineNames() {
		List<String> names = new ArrayList<>();
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection != null) {
			for (PlayerInfo info : connection.getOnlinePlayers()) {
				names.add(info.getProfile().name());
			}
		}
		return names;
	}
}
