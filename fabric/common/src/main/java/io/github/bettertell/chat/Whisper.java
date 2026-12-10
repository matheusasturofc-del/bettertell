package io.github.bettertell.chat;

/**
 * A private message seen in chat.
 *
 * @param player   the other player (sender when incoming, recipient when outgoing)
 * @param text     the message itself
 * @param outgoing true when we sent it
 */
public record Whisper(String player, String text, boolean outgoing) {
}
