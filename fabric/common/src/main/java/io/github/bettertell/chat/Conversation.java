package io.github.bettertell.chat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** All messages exchanged with one player. */
public final class Conversation {
	private static final int MAX_MESSAGES = 500;

	private String playerName;
	private final List<ChatMessage> messages = new ArrayList<>();
	private int unread;
	private long lastActivity;
	private boolean pinned;
	private boolean muted;

	public Conversation(String playerName) {
		this.playerName = playerName;
		this.lastActivity = System.currentTimeMillis();
	}

	public String playerName() {
		return playerName;
	}

	/** Keeps the capitalisation the server used most recently. */
	void setPlayerName(String playerName) {
		this.playerName = playerName;
	}

	public List<ChatMessage> messages() {
		return Collections.unmodifiableList(messages);
	}

	public int unread() {
		return unread;
	}

	public long lastActivity() {
		return lastActivity;
	}

	public void markRead() {
		if (unread > 0) {
			unread = 0;
			ConversationManager.get().markDirty();
		}
	}

	/** Pinned conversations stay at the top of the list. */
	public boolean pinned() {
		return pinned;
	}

	public void setPinned(boolean pinned) {
		this.pinned = pinned;
		ConversationManager.get().markDirty();
	}

	/** A muted conversation still records messages, but without toasts or sounds. */
	public boolean muted() {
		return muted;
	}

	public void setMuted(boolean muted) {
		this.muted = muted;
		ConversationManager.get().markDirty();
	}

	/** Whether the player's name or any message contains the text (case and accents ignored). */
	public boolean matches(String query) {
		if (Search.contains(playerName, query)) {
			return true;
		}
		for (ChatMessage message : messages) {
			if (Search.contains(message.text, query)) {
				return true;
			}
		}
		return false;
	}

	/** Restores a conversation read from the history file. */
	void restore(List<ChatMessage> saved, int unread, long lastActivity, boolean pinned, boolean muted) {
		messages.clear();
		messages.addAll(saved);
		while (messages.size() > MAX_MESSAGES) {
			messages.remove(0);
		}
		this.unread = unread;
		this.lastActivity = lastActivity;
		this.pinned = pinned;
		this.muted = muted;
	}

	void addIncoming(String text, boolean countUnread) {
		add(new ChatMessage(false, text, System.currentTimeMillis(), true));
		if (countUnread) {
			unread++;
		}
	}

	/** A message the server tells us we sent. Confirms a pending one from the window if there is one. */
	void addOutgoingEcho(String text) {
		long now = System.currentTimeMillis();
		for (ChatMessage message : messages) {
			if (message.outgoing && message.isPending(now)) {
				message.confirmed = true;
				message.text = text;
				lastActivity = now;
				ConversationManager.get().markDirty();
				return;
			}
		}
		add(new ChatMessage(true, text, now, true));
	}

	/** A message typed in the window, shown right away and confirmed once the server echoes it. */
	void addOutgoingPending(String text) {
		add(new ChatMessage(true, text, System.currentTimeMillis(), false));
	}

	/**
	 * The newest message we sent, if the server refused it: while it is, the window warns that messages
	 * to this player are not getting through. Messages still waiting for an answer are skipped.
	 */
	public ChatMessage refusedMessage() {
		long now = System.currentTimeMillis();
		for (int i = messages.size() - 1; i >= 0; i--) {
			ChatMessage message = messages.get(i);
			if (message.outgoing && !message.isPending(now)) {
				return message.isFailed() ? message : null;
			}
		}
		return null;
	}

	private void add(ChatMessage message) {
		messages.add(message);
		if (messages.size() > MAX_MESSAGES) {
			messages.remove(0);
		}
		lastActivity = message.timestamp;
		ConversationManager.get().markDirty();
	}
}
