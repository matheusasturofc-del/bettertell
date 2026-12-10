package io.github.bettertell.chat;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Recognises the answer a server gives when it refuses a private message: the player is offline or
 * unknown, has blocked you or turned messages off, you are muted, and so on. Only consulted for a few
 * seconds after a message is sent from the window, so a match is about that message.
 */
public final class DeliveryFailure {
	/** How long after sending a refusal still counts for that message. */
	public static final long WINDOW_MS = 6_000;

	/** Vanilla translation keys of command errors that mean the message did not go out. */
	public static final List<String> VANILLA_KEYS = List.of(
		"argument.entity.notfound.player",
		"argument.entity.notfound.entity",
		"argument.player.unknown",
		"command.unknown.command",
		"command.unknown.argument",
		"commands.message.display.blocked");

	/** Lower case, without accents. */
	private static final List<String> PHRASES = List.of(
		// English (vanilla, Hypixel, EssentialsX, CMI and other common plugins)
		"cannot message", "can't message", "cannot send", "can't send", "unable to send", "you can't whisper",
		"is not online", "isn't online", "not online", "is offline", "player not found", "no player was found",
		"can't find a player", "cannot find player", "could not find player", "couldn't find player",
		"has messages disabled", "messages disabled", "disabled private messages", "has private messages",
		"is ignoring you", "has blocked you", "you are muted", "you're muted", "you have been muted",
		"unknown or incomplete command", "unknown command", "chat disabled", "chat is not allowed",
		// Português
		"nao pode enviar", "nao e possivel enviar", "nao foi possivel enviar", "nao pode mandar",
		"nao esta online", "esta offline", "jogador nao encontrado", "nenhum jogador", "nao foi possivel encontrar",
		"desativou as mensagens", "mensagens desativadas", "mensagens privadas desativadas", "esta te ignorando",
		"esta ignorando voce", "te bloqueou", "voce esta silenciado", "voce esta mutado", "comando desconhecido",
		"chat desativado", "chat nao e permitido",
		// Español
		"no puedes enviar", "no se puede enviar", "no se pudo enviar", "no esta conectado", "no esta en linea",
		"esta desconectado", "jugador no encontrado", "no se encontro", "ningun jugador", "mensajes desactivados",
		"desactivado los mensajes", "te esta ignorando", "te ha bloqueado", "te bloqueo", "estas silenciado",
		"comando desconocido", "chat desactivado");

	private DeliveryFailure() {
	}

	/** Whether a line of text from the server reads as a refused private message. */
	public static boolean matchesText(String text) {
		String plain = normalize(text);
		if (plain.isEmpty()) {
			return false;
		}
		for (String phrase : PHRASES) {
			if (plain.contains(phrase)) {
				return true;
			}
		}
		return false;
	}

	private static String normalize(String text) {
		String lower = text.replace('’', '\'').toLowerCase(Locale.ROOT).strip();
		return Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
	}
}
