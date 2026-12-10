package io.github.bettertell.paper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** One player's conversation with another player. */
public final class Conversation {
	public record Message(boolean outgoing, String text, long timestamp) {
	}

	private final UUID otherId;
	private String otherName;
	private final List<Message> messages = new ArrayList<>();
	private int unread;
	private long lastActivity = System.currentTimeMillis();

	Conversation(UUID otherId, String otherName) {
		this.otherId = otherId;
		this.otherName = otherName;
	}

	public UUID otherId() {
		return otherId;
	}

	public String otherName() {
		return otherName;
	}

	void rename(String name) {
		this.otherName = name;
	}

	public List<Message> messages() {
		return Collections.unmodifiableList(messages);
	}

	public int unread() {
		return unread;
	}

	public long lastActivity() {
		return lastActivity;
	}

	public void markRead() {
		unread = 0;
	}

	void add(Message message, boolean countUnread, int limit) {
		messages.add(message);
		while (messages.size() > limit) {
			messages.remove(0);
		}
		if (countUnread) {
			unread++;
		}
		lastActivity = message.timestamp();
	}
}
