package io.github.bettertell.chat;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WhisperParserTest {
	private static final String ME = "Matheus";

	private static void in(String line, String player, String text) {
		assertEquals(Optional.of(new Whisper(player, text, false)), WhisperParser.parse(line, ME), line);
	}

	private static void out(String line, String player, String text) {
		assertEquals(Optional.of(new Whisper(player, text, true)), WhisperParser.parse(line, ME), line);
	}

	private static void none(String line) {
		assertTrue(WhisperParser.parse(line, ME).isEmpty(), line);
	}

	@Test
	void essentials() {
		in("[Steve -> me] hello there", "Steve", "hello there");
		out("[me -> Steve] hi", "Steve", "hi");
		in("[[VIP] Steve -> eu] oi", "Steve", "oi");
		out("[eu -> Alex_2] tudo bem?", "Alex_2", "tudo bem?");
		in("§6[§cSteve §6-> §cme§6] §rhey", "Steve", "hey");
		in("[Steve → Matheus] yo", "Steve", "yo");
	}

	@Test
	void networks() {
		in("From [MVP+] Steve: gg", "Steve", "gg");
		out("To [VIP] Alex: gg wp", "Alex", "gg wp");
		in("De Steve: vamos?", "Steve", "vamos?");
		out("Para Steve: bora", "Steve", "bora");
		in("Steve -> You: plain arrow", "Steve", "plain arrow");
		out("You » Steve: plain arrow back", "Steve", "plain arrow back");
	}

	@Test
	void vanillaText() {
		in("Steve whispers to you: psst", "Steve", "psst");
		out("You whisper to Steve: what", "Steve", "what");
		in("Steve sussurra para você: oi", "Steve", "oi");
		out("Você sussurra para Steve: oi", "Steve", "oi");
		in(".BedrockGuy whispers to you: hi", ".BedrockGuy", "hi");
		in("Steve te susurra: hola", "Steve", "hola");
		out("Le susurras a Steve: ¿qué tal?", "Steve", "¿qué tal?");
		in("[Steve -> yo] hola", "Steve", "hola");
		out("[yo -> Steve] adiós", "Steve", "adiós");
	}

	@Test
	void notWhispers() {
		none("<Steve> From Bob: hi");
		none("To claim your reward: click here");
		none("To join, type: /join");
		none("From now on: no pvp");
		none("Steve: hello everyone");
		none("[Server] Restarting in 5 minutes");
		none("[Steve -> Alex] not about me");
		none("Steve joined the game");
	}
}
