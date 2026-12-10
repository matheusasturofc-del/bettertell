package io.github.bettertell;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.bettertell.chat.WhisperDetector;
import io.github.bettertell.gui.WhisperScreen;
import net.fabricmc.api.ClientModInitializer;
import io.github.bettertell.gui.CanvasImpl;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.ServerData;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/** Fabric entrypoint for Minecraft 1.21.7: wires game events to the shared {@link BetterTellCore}. */
public final class BetterTellClient implements ClientModInitializer {
	private static KeyMapping openKey;

	@Override
	public void onInitializeClient() {
		Platform.set(new PlatformImpl());
		BetterTellConfig.get();

		openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.bettertell.open", InputConstants.KEY_U, KeyMapping.CATEGORY_MULTIPLAYER));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			BetterTellCore.tick();
			while (openKey.consumeClick()) {
				BetterTellCore.requestOpen(null);
			}
			if (mc.player != null && BetterTellCore.consumeOpenRequest()) {
				mc.setScreen(new WhisperScreen(BetterTellCore.openTarget()));
			}
		});

		ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, timestamp) ->
			BetterTellCore.handle(WhisperDetector.fromChat(message, signed, sender != null ? sender.getName() : null, params)));
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
			overlay || BetterTellCore.handleGame(message));

		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> BetterTellCore.saveNow());
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> BetterTellCore.saveNow());

		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
			ServerData server = handler.getServerData();
			BetterTellCore.onJoin(server != null ? server.ip : "singleplayer");
		});

		HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath(BetterTellCore.MOD_ID, "unread"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			BetterTellCore.renderHud(new CanvasImpl(g, mc.font), mc.font, mc.screen instanceof WhisperScreen);
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
			literal("bettertell")
				.executes(ctx -> {
					BetterTellCore.requestOpen(null);
					return 1;
				})
				.then(argument("player", StringArgumentType.word())
					.suggests((ctx, builder) -> {
						String typed = builder.getRemainingLowerCase();
						for (String name : Platform.get().onlinePlayerNames()) {
							if (name.toLowerCase(java.util.Locale.ROOT).startsWith(typed)) {
								builder.suggest(name);
							}
						}
						return builder.buildFuture();
					})
					.executes(ctx -> {
						BetterTellCore.requestOpen(StringArgumentType.getString(ctx, "player"));
						return 1;
					}))));

		BetterTellCore.LOGGER.info("BetterTell ready");
	}
}
