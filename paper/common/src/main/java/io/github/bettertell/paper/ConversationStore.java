package io.github.bettertell.paper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Every player's conversations, kept in memory until the server stops. */
public final class ConversationStore {
	private final Map<UUID, Map<UUID, Conversation>> byOwner = new HashMap<>();
	private final int historySize;

	public ConversationStore(int historySize) {
		this.historySize = Math.max(10, historySize);
	}

	public Conversation get(UUID owner, UUID other, String otherName) {
		Conversation conversation = byOwner.computeIfAbsent(owner, k -> new LinkedHashMap<>())
			.computeIfAbsent(other, k -> new Conversation(other, otherName));
		conversation.rename(otherName);
		return conversation;
	}

	public Conversation findByName(UUID owner, String name) {
		Map<UUID, Conversation> all = byOwner.get(owner);
		if (all == null) {
			return null;
		}
		for (Conversation conversation : all.values()) {
			if (conversation.otherName().equalsIgnoreCase(name)) {
				return conversation;
			}
		}
		return null;
	}

	/** Most recent first. */
	public List<Conversation> list(UUID owner) {
		List<Conversation> list = new ArrayList<>(byOwner.getOrDefault(owner, Map.of()).values());
		list.sort(Comparator.comparingLong(Conversation::lastActivity).reversed());
		return list;
	}

	/**
	 * Records, on the sender's side only, a message that could not be delivered. Only for a conversation
	 * that already exists, so a typo in a name does not start a new one.
	 */
	public void recordFailed(UUID owner, String otherName, String text) {
		Conversation conversation = findByName(owner, otherName);
		if (conversation != null) {
			conversation.add(new Conversation.Message(true, text, System.currentTimeMillis(), true), false, historySize);
		}
	}

	/** Records a message on both sides. */
	public void record(UUID from, String fromName, UUID to, String toName, String text, boolean countUnread) {
		long now = System.currentTimeMillis();
		get(from, to, toName).add(new Conversation.Message(true, text, now, false), false, historySize);
		get(to, from, fromName).add(new Conversation.Message(false, text, now, false), countUnread, historySize);
	}
}
