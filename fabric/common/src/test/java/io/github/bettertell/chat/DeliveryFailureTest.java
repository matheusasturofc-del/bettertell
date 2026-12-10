package io.github.bettertell.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeliveryFailureTest {
	@Test
	void refusals() {
		assertTrue(DeliveryFailure.matchesText("Você não pode enviar mensagens para este jogador."));
		assertTrue(DeliveryFailure.matchesText("You cannot message this player."));
		assertTrue(DeliveryFailure.matchesText("That player is not online!"));
		assertTrue(DeliveryFailure.matchesText("Can't find a player by the name of 'Steve'"));
		assertTrue(DeliveryFailure.matchesText("Error: Player not found."));
		assertTrue(DeliveryFailure.matchesText("No player was found"));
		assertTrue(DeliveryFailure.matchesText("Nenhum jogador foi encontrado"));
		assertTrue(DeliveryFailure.matchesText("Steve está te ignorando."));
		assertTrue(DeliveryFailure.matchesText("Ese jugador no está conectado."));
		assertTrue(DeliveryFailure.matchesText("You can’t send messages while muted"));
	}

	@Test
	void notRefusals() {
		assertFalse(DeliveryFailure.matchesText("[MVP+] koufaxx deslizou no lobby!"));
		assertFalse(DeliveryFailure.matchesText("Você pode coletar a recompensa de hoje do calendário natalino!"));
		assertFalse(DeliveryFailure.matchesText("Steve joined the game"));
		assertFalse(DeliveryFailure.matchesText(""));
	}
}
