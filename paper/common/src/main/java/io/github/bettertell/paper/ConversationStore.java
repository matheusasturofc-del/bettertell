package io.github.bettertell.paper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.Bukkit;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Every player's conversations and block list. With history on they are saved under
 * plugins/BetterTell/history/&lt;uuid&gt;.json, so they survive restarts; a player's file is read the
 * first time it is needed.
 */
public final class ConversationStore {
	private static final Gson GSON = new GsonBuilder().create();

	/** One player's data. */
	static final class Owner {
		final Map<UUID, Conversation> conversations = new LinkedHashMap<>();
		final Set<UUID> blocked = new HashSet<>();
	}

	/** One search hit. */
	public record Hit(Conversation conversation, Conversation.Message message) {
	}

	private final BetterTellPlugin plugin;
	private final Map<UUID, Owner> owners = new HashMap<>();
	private final Set<UUID> dirty = new HashSet<>();
	private final int historySize;
	private final boolean persistent;
	private final Path dir;

	public ConversationStore(BetterTellPlugin plugin, int historySize, boolean persistent) {
		this.plugin = plugin;
		this.historySize = Math.max(10, historySize);
		this.persistent = persistent;
		this.dir = plugin.getDataFolder().toPath().resolve("history");
	}

	private Owner owner(UUID id) {
		return owners.computeIfAbsent(id, this::load);
	}

	private void changed(UUID owner) {
		if (persistent) {
			dirty.add(owner);
		}
	}

	public Conversation get(UUID owner, UUID other, String otherName) {
		Owner data = owner(owner);
		Conversation conversation = data.conversations.get(other);
		if (conversation == null) {
			conversation = new Conversation(other, otherName);
			data.conversations.put(other, conversation);
			changed(owner);
		} else if (!conversation.otherName().equals(otherName)) {
			conversation.rename(otherName);
			changed(owner);
		}
		return conversation;
	}

	public Conversation findByName(UUID owner, String name) {
		for (Conversation conversation : owner(owner).conversations.values()) {
			if (conversation.otherName().equalsIgnoreCase(name)) {
				return conversation;
			}
		}
		return null;
	}

	/** Pinned first, then the most recent. */
	public List<Conversation> list(UUID owner) {
		List<Conversation> list = new ArrayList<>(owner(owner).conversations.values());
		list.sort(Comparator.comparing(Conversation::pinned).reversed()
			.thenComparing(Comparator.comparingLong(Conversation::lastActivity).reversed()));
		return list;
	}

	public int totalUnread(UUID owner) {
		int total = 0;
		for (Conversation conversation : owner(owner).conversations.values()) {
			total += conversation.unread();
		}
		return total;
	}

	public void markRead(UUID owner, Conversation conversation) {
		if (conversation.markRead()) {
			changed(owner);
		}
	}

	public void setPinned(UUID owner, Conversation conversation, boolean pinned) {
		conversation.setPinned(pinned);
		changed(owner);
	}

	public void setMuted(UUID owner, Conversation conversation, boolean muted) {
		conversation.setMuted(muted);
		changed(owner);
	}

	public void remove(UUID owner, Conversation conversation) {
		owner(owner).conversations.remove(conversation.otherId());
		changed(owner);
	}

	public boolean isBlocked(UUID owner, UUID other) {
		return owner(owner).blocked.contains(other);
	}

	public void setBlocked(UUID owner, UUID other, boolean blocked) {
		if (blocked ? owner(owner).blocked.add(other) : owner(owner).blocked.remove(other)) {
			changed(owner);
		}
	}

	public Set<UUID> blocked(UUID owner) {
		return Set.copyOf(owner(owner).blocked);
	}

	/** Messages containing the text, newest first (case and accents ignored). */
	public List<Hit> search(UUID owner, String query, int limit) {
		String needle = fold(query.strip());
		List<Hit> hits = new ArrayList<>();
		if (needle.isEmpty()) {
			return hits;
		}
		for (Conversation conversation : owner(owner).conversations.values()) {
			boolean nameMatches = fold(conversation.otherName()).contains(needle);
			for (Conversation.Message message : conversation.messages()) {
				if (nameMatches || fold(message.text()).contains(needle)) {
					hits.add(new Hit(conversation, message));
				}
			}
		}
		hits.sort(Comparator.comparingLong((Hit h) -> h.message().timestamp()).reversed());
		return hits.size() > limit ? new ArrayList<>(hits.subList(0, limit)) : hits;
	}

	static String fold(String text) {
		return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
	}

	/** Records a delivered message on both sides. */
	public void record(UUID from, String fromName, UUID to, String toName, String text, long timestamp, boolean countUnread) {
		get(from, to, toName).add(new Conversation.Message(true, text, timestamp, Conversation.Status.SENT), false, historySize);
		get(to, from, fromName).add(new Conversation.Message(false, text, timestamp, Conversation.Status.SENT), countUnread, historySize);
		changed(from);
		changed(to);
	}

	/** Records, on the recipient's side only, mail that waited for them. */
	public void recordIncoming(UUID owner, UUID from, String fromName, String text, long timestamp) {
		get(owner, from, fromName).add(new Conversation.Message(false, text, timestamp, Conversation.Status.SENT), true, historySize);
		changed(owner);
	}

	/** Records, on the sender's side only, a message that was refused or is waiting for the other player. */
	public Conversation.Message recordOutgoing(UUID owner, UUID other, String otherName, String text, Conversation.Status status) {
		Conversation.Message message = new Conversation.Message(true, text, System.currentTimeMillis(), status);
		get(owner, other, otherName).add(message, false, historySize);
		changed(owner);
		return message;
	}

	/**
	 * Records a refused message on the sender's side, only in a conversation that already exists, so a typo
	 * in a name does not start a new one.
	 */
	public void recordFailed(UUID owner, String otherName, String text) {
		Conversation conversation = findByName(owner, otherName);
		if (conversation != null) {
			recordOutgoing(owner, conversation.otherId(), conversation.otherName(), text, Conversation.Status.FAILED);
		}
	}

	/** Marks a message that was waiting for the other player as delivered (or refused). */
	public void settleQueued(UUID owner, UUID other, String text, long timestamp, Conversation.Status status) {
		Conversation conversation = owner(owner).conversations.get(other);
		if (conversation == null) {
			return;
		}
		for (Conversation.Message message : conversation.messages()) {
			if (message.queued() && message.text().equals(text) && Math.abs(message.timestamp() - timestamp) < 5_000) {
				message.setStatus(status);
				changed(owner);
				return;
			}
		}
	}

	// ---------------------------------------------------------------- files

	private static final class FileData {
		int version = 1;
		List<String> blocked = new ArrayList<>();
		List<SavedConversation> conversations = new ArrayList<>();
	}

	private static final class SavedConversation {
		String id;
		String name;
		int unread;
		long last;
		boolean pinned;
		boolean muted;
		List<SavedMessage> messages = new ArrayList<>();
	}

	private static final class SavedMessage {
		boolean out;
		long time;
		String text;
		String status;
	}

	private Owner load(UUID id) {
		Owner data = new Owner();
		Path path = dir.resolve(id + ".json");
		if (!persistent || !Files.exists(path)) {
			return data;
		}
		try (Reader reader = Files.newBufferedReader(path)) {
			FileData file = GSON.fromJson(reader, FileData.class);
			if (file == null) {
				return data;
			}
			if (file.blocked != null) {
				for (String blocked : file.blocked) {
					data.blocked.add(UUID.fromString(blocked));
				}
			}
			if (file.conversations != null) {
				for (SavedConversation saved : file.conversations) {
					UUID other = UUID.fromString(saved.id);
					List<Conversation.Message> messages = new ArrayList<>();
					if (saved.messages != null) {
						for (SavedMessage m : saved.messages) {
							if (m.text != null) {
								Conversation.Status status = m.status == null ? Conversation.Status.SENT : Conversation.Status.valueOf(m.status);
								messages.add(new Conversation.Message(m.out, m.text, m.time, status));
							}
						}
					}
					while (messages.size() > historySize) {
						messages.remove(0);
					}
					Conversation conversation = new Conversation(other, saved.name == null ? "?" : saved.name);
					conversation.restore(messages, Math.max(0, saved.unread), saved.last, saved.pinned, saved.muted);
					data.conversations.put(other, conversation);
				}
			}
		} catch (Exception e) {
			plugin.getLogger().log(Level.WARNING, "Could not read " + path, e);
		}
		return data;
	}

	private String serialize(Owner data) {
		FileData file = new FileData();
		data.blocked.forEach(id -> file.blocked.add(id.toString()));
		for (Conversation conversation : data.conversations.values()) {
			SavedConversation saved = new SavedConversation();
			saved.id = conversation.otherId().toString();
			saved.name = conversation.otherName();
			saved.unread = conversation.unread();
			saved.last = conversation.lastActivity();
			saved.pinned = conversation.pinned();
			saved.muted = conversation.muted();
			for (Conversation.Message message : conversation.messages()) {
				SavedMessage m = new SavedMessage();
				m.out = message.outgoing();
				m.time = message.timestamp();
				m.text = message.text();
				m.status = message.status() == Conversation.Status.SENT ? null : message.status().name();
				saved.messages.add(m);
			}
			file.conversations.add(saved);
		}
		return GSON.toJson(file);
	}

	/** Writes the changed players' files: the JSON is made here, the writing happens off the main thread. */
	public void saveChanged(boolean async) {
		if (dirty.isEmpty()) {
			return;
		}
		Map<UUID, String> snapshot = new HashMap<>();
		for (UUID id : dirty) {
			snapshot.put(id, serialize(owner(id)));
		}
		dirty.clear();
		Runnable write = () -> snapshot.forEach(this::write);
		if (async) {
			Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
		} else {
			write.run();
		}
	}

	private void write(UUID id, String json) {
		Path path = dir.resolve(id + ".json");
		try {
			Files.createDirectories(dir);
			Path temp = dir.resolve(id + ".json.tmp");
			try (Writer writer = Files.newBufferedWriter(temp)) {
				writer.write(json);
			}
			Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			plugin.getLogger().log(Level.WARNING, "Could not save " + path, e);
		}
	}

	/** Forgets players that are offline and saved, so memory does not grow forever. */
	public void unloadOffline() {
		owners.keySet().removeIf(id -> !dirty.contains(id) && Bukkit.getPlayer(id) == null);
	}
}
