package io.github.bettertell.paper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** One player's conversation with another player. */
public final class Conversation {
	/** What happened to a message we sent. */
	public enum Status { SENT, FAILED, QUEUED }

	public static final class Message {
		private final boolean outgoing;
		private final String text;
		private final long timestamp;
		private Status status;

		public Message(boolean outgoing, String text, long timestamp, Status status) {
			this.outgoing = outgoing;
			this.text = text;
			this.timestamp = timestamp;
			this.status = status;
		}

		public boolean outgoing() {
			return outgoing;
		}

		public String text() {
			return text;
		}

		public long timestamp() {
			return timestamp;
		}

		public Status status() {
			return status;
		}

		/** A message we tried to send that never reached the other player. */
		public boolean failed() {
			return status == Status.FAILED;
		}

		/** A message waiting for the other player to join. */
		public boolean queued() {
			return status == Status.QUEUED;
		}

		void setStatus(Status status) {
			this.status = status;
		}
	}

	private final UUID otherId;
	private String otherName;
	private final List<Message> messages = new ArrayList<>();
	private int unread;
	private long lastActivity = System.currentTimeMillis();
	private boolean pinned;
	private boolean muted;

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

	public boolean pinned() {
		return pinned;
	}

	public boolean muted() {
		return muted;
	}

	void setPinned(boolean pinned) {
		this.pinned = pinned;
	}

	void setMuted(boolean muted) {
		this.muted = muted;
	}

	/** Returns true if there was anything unread. */
	public boolean markRead() {
		boolean had = unread > 0;
		unread = 0;
		return had;
	}

	void add(Message message, boolean countUnread, int limit) {
		messages.add(message);
		while (messages.size() > limit) {
			messages.remove(0);
		}
		if (countUnread) {
			unread++;
		}
		lastActivity = Math.max(lastActivity, message.timestamp());
	}

	/** Restores what the history file holds. */
	void restore(List<Message> saved, int unread, long lastActivity, boolean pinned, boolean muted) {
		messages.clear();
		messages.addAll(saved);
		this.unread = unread;
		this.lastActivity = lastActivity;
		this.pinned = pinned;
		this.muted = muted;
	}
}
