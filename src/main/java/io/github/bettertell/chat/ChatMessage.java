package io.github.bettertell.chat;

/** One private message inside a conversation. */
public final class ChatMessage {
	/** How long a message we sent waits for the server's echo before we stop showing it as pending. */
	public static final long PENDING_TIMEOUT_MS = 10_000;

	public final boolean outgoing;
	public final long timestamp;
	public String text;
	/** False while a message we sent from the window has not been echoed back by the server yet. */
	public boolean confirmed;

	public ChatMessage(boolean outgoing, String text, long timestamp, boolean confirmed) {
		this.outgoing = outgoing;
		this.text = text;
		this.timestamp = timestamp;
		this.confirmed = confirmed;
	}

	public boolean isPending(long now) {
		return !confirmed && now - timestamp < PENDING_TIMEOUT_MS;
	}
}
