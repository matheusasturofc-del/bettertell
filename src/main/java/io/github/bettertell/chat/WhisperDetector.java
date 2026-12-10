package io.github.bettertell.chat;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;

import java.util.Optional;

/** Turns what the server sends into {@link Whisper}s. */
public final class WhisperDetector {
	private static final String KEY_INCOMING = "commands.message.display.incoming";
	private static final String KEY_OUTGOING = "commands.message.display.outgoing";

	private WhisperDetector() {
	}

	/** A signed or unsigned player chat message: vanilla /tell, /msg and /w arrive this way. */
	public static Optional<Whisper> fromChat(Component message, PlayerChatMessage signed, GameProfile sender, ChatType.Bound params) {
		Optional<ResourceKey<ChatType>> type = params == null ? Optional.empty() : params.chatType().unwrapKey();
		if (type.isPresent()) {
			ResourceKey<ChatType> key = type.get();
			if (key.equals(ChatType.MSG_COMMAND_INCOMING)) {
				String name = sender != null && sender.name() != null ? sender.name() : params.name().getString();
				return Optional.of(new Whisper(name, content(message, signed), false));
			}
			if (key.equals(ChatType.MSG_COMMAND_OUTGOING)) {
				Optional<String> target = params.targetName().map(Component::getString);
				if (target.isPresent()) {
					return Optional.of(new Whisper(target.get(), content(message, signed), true));
				}
			}
			if (key.equals(ChatType.CHAT) || key.equals(ChatType.SAY_COMMAND) || key.equals(ChatType.EMOTE_COMMAND)
				|| key.equals(ChatType.TEAM_MSG_COMMAND_INCOMING) || key.equals(ChatType.TEAM_MSG_COMMAND_OUTGOING)) {
				return Optional.empty();
			}
		}
		// A chat type made up by the server: fall back to reading the text.
		return fromGame(message);
	}

	/** A system message: plugin servers send private messages this way. */
	public static Optional<Whisper> fromGame(Component message) {
		if (message.getContents() instanceof TranslatableContents translatable) {
			String key = translatable.getKey();
			Object[] args = translatable.getArgs();
			if ((KEY_INCOMING.equals(key) || KEY_OUTGOING.equals(key)) && args.length >= 2) {
				return Optional.of(new Whisper(argString(args[0]), argString(args[1]), KEY_OUTGOING.equals(key)));
			}
		}
		return WhisperParser.parse(message.getString(), ownName());
	}

	private static String content(Component message, PlayerChatMessage signed) {
		if (signed != null) {
			return signed.decoratedContent().getString();
		}
		if (message.getContents() instanceof TranslatableContents translatable) {
			Object[] args = translatable.getArgs();
			if (args.length > 0) {
				return argString(args[args.length - 1]);
			}
		}
		return message.getString();
	}

	private static String argString(Object arg) {
		return arg instanceof Component component ? component.getString() : String.valueOf(arg);
	}

	private static String ownName() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null ? mc.player.getGameProfile().name() : null;
	}
}
