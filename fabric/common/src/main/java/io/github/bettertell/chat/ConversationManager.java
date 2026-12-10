package io.github.bettertell.chat;

import io.github.bettertell.BetterTellConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Keeps conversations separately for each server. With history on (the default) each server's
 * conversations, pins, mutes and blocks are saved to a file and come back the next time you join.
 */
public final class ConversationManager {
	private static final ConversationManager INSTANCE = new ConversationManager();
	/** Changes are written at most this often. */
	private static final long SAVE_DELAY_MS = 2_000;

	/** Everything kept for one server. */
	static final class ServerData {
		final Map<String, Conversation> conversations = new LinkedHashMap<>();
		final Set<String> blocked = new HashSet<>();
	}

	private final Map<String, ServerData> byServer = new HashMap<>();
	private String serverKey = "none";
	private boolean dirty;
	private long dirtySince;

	public static ConversationManager get() {
		return INSTANCE;
	}

	/** Switches to a server's conversations, loading its saved history the first time. */
	public void setServer(String key) {
		saveNow();
		serverKey = key == null ? "none" : key.toLowerCase(Locale.ROOT);
		if (!byServer.containsKey(serverKey)) {
			ServerData data = BetterTellConfig.get().saveHistory ? HistoryStore.load(serverKey) : null;
			byServer.put(serverKey, data != null ? data : new ServerData());
		}
	}

	private ServerData data() {
		return byServer.computeIfAbsent(serverKey, k -> new ServerData());
	}

	private Map<String, Conversation> current() {
		return data().conversations;
	}

	public void markDirty() {
		if (!dirty) {
			dirty = true;
			dirtySince = System.currentTimeMillis();
		}
	}

	/** Called every tick: writes pending changes a moment after they happen. */
	public void tick() {
		if (dirty && System.currentTimeMillis() - dirtySince >= SAVE_DELAY_MS) {
			saveNow();
		}
	}

	public void saveNow() {
		if (!dirty) {
			return;
		}
		dirty = false;
		if (BetterTellConfig.get().saveHistory && !"none".equals(serverKey)) {
			HistoryStore.save(serverKey, data());
		}
	}

	public Conversation getOrCreate(String playerName) {
		String key = playerName.toLowerCase(Locale.ROOT);
		Conversation conversation = current().get(key);
		if (conversation == null) {
			conversation = new Conversation(playerName);
			current().put(key, conversation);
			markDirty();
		}
		conversation.setPlayerName(playerName);
		return conversation;
	}

	public Conversation find(String playerName) {
		return current().get(playerName.toLowerCase(Locale.ROOT));
	}

	public void remove(Conversation conversation) {
		current().values().remove(conversation);
		markDirty();
	}

	/** Pinned conversations first, then the most recent. */
	public List<Conversation> sorted() {
		List<Conversation> list = new ArrayList<>(current().values());
		list.sort(Comparator.comparing(Conversation::pinned).reversed()
			.thenComparing(Comparator.comparingLong(Conversation::lastActivity).reversed()));
		return list;
	}

	/** Like {@link #sorted()}, only the conversations whose player or messages match the search. */
	public List<Conversation> search(String query) {
		if (query == null || query.isBlank()) {
			return sorted();
		}
		List<Conversation> list = new ArrayList<>();
		for (Conversation conversation : sorted()) {
			if (conversation.matches(query)) {
				list.add(conversation);
			}
		}
		return list;
	}

	public int totalUnread() {
		int total = 0;
		for (Conversation conversation : current().values()) {
			total += conversation.unread();
		}
		return total;
	}

	public boolean isBlocked(String playerName) {
		return playerName != null && data().blocked.contains(playerName.toLowerCase(Locale.ROOT));
	}

	public void setBlocked(String playerName, boolean blocked) {
		String key = playerName.toLowerCase(Locale.ROOT);
		if (blocked ? data().blocked.add(key) : data().blocked.remove(key)) {
			markDirty();
		}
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
		markDirty();
		return true;
	}

	public void sentFromWindow(String playerName, String text) {
		getOrCreate(playerName).addOutgoingPending(text);
	}
}
