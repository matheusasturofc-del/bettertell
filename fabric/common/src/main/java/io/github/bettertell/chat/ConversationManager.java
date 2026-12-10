package io.github.bettertell.chat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Keeps conversations in memory, separately for each server, for as long as the game runs.
 */
public final class ConversationManager {
	private static final ConversationManager INSTANCE = new ConversationManager();

	private final Map<String, Map<String, Conversation>> byServer = new HashMap<>();
	private String serverKey = "none";

	public static ConversationManager get() {
		return INSTANCE;
	}

	public void setServer(String key) {
		serverKey = key == null ? "none" : key.toLowerCase(Locale.ROOT);
	}

	private Map<String, Conversation> current() {
		return byServer.computeIfAbsent(serverKey, k -> new LinkedHashMap<>());
	}

	public Conversation getOrCreate(String playerName) {
		String key = playerName.toLowerCase(Locale.ROOT);
		Conversation conversation = current().computeIfAbsent(key, k -> new Conversation(playerName));
		conversation.setPlayerName(playerName);
		return conversation;
	}

	public Conversation find(String playerName) {
		return current().get(playerName.toLowerCase(Locale.ROOT));
	}

	public void remove(Conversation conversation) {
		current().values().remove(conversation);
	}

	/** Most recent conversation first. */
	public List<Conversation> sorted() {
		List<Conversation> list = new ArrayList<>(current().values());
		list.sort(Comparator.comparingLong(Conversation::lastActivity).reversed());
		return list;
	}

	public int totalUnread() {
		int total = 0;
		for (Conversation conversation : current().values()) {
			total += conversation.unread();
		}
		return total;
	}

	public Conversation receive(Whisper whisper, boolean countUnread) {
		Conversation conversation = getOrCreate(whisper.player());
		if (whisper.outgoing()) {
			conversation.addOutgoingEcho(whisper.text());
		} else {
			conversation.addIncoming(whisper.text(), countUnread);
		}
		return conversation;
	}

	/**
	 * The server refused a message: marks the newest message sent from the window in the last few seconds
	 * as not delivered. Returns false when nothing was waiting for an answer.
	 */
	public boolean refuseLatestPending(String reason) {
		long now = System.currentTimeMillis();
		ChatMessage latest = null;
		for (Conversation conversation : current().values()) {
			for (ChatMessage message : conversation.messages()) {
				if (message.outgoing && message.isPending(now) && now - message.timestamp <= DeliveryFailure.WINDOW_MS
					&& (latest == null || message.timestamp >= latest.timestamp)) {
					latest = message;
				}
			}
		}
		if (latest == null) {
			return false;
		}
		latest.failure = reason;
		return true;
	}

	public void sentFromWindow(String playerName, String text) {
		getOrCreate(playerName).addOutgoingPending(text);
	}
}
