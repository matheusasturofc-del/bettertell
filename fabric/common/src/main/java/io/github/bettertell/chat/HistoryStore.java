package io.github.bettertell.chat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.bettertell.BetterTellCore;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Saves each server's conversations to config/bettertell/history/&lt;server&gt;.json. */
final class HistoryStore {
	private static final Gson GSON = new GsonBuilder().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("bettertell").resolve("history");

	private HistoryStore() {
	}

	// The file format. Short field names keep long histories small.
	private static final class FileData {
		int version = 1;
		List<String> blocked = new ArrayList<>();
		List<SavedConversation> conversations = new ArrayList<>();
	}

	private static final class SavedConversation {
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
		String failure;
	}

	static Path file(String serverKey) {
		String safe = serverKey.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
		return DIR.resolve((safe.isEmpty() ? "server" : safe) + ".json");
	}

	static ConversationManager.ServerData load(String serverKey) {
		Path path = file(serverKey);
		if (!Files.exists(path)) {
			return null;
		}
		try (Reader reader = Files.newBufferedReader(path)) {
			FileData file = GSON.fromJson(reader, FileData.class);
			if (file == null) {
				return null;
			}
			ConversationManager.ServerData data = new ConversationManager.ServerData();
			if (file.blocked != null) {
				for (String name : file.blocked) {
					data.blocked.add(name.toLowerCase(Locale.ROOT));
				}
			}
			if (file.conversations != null) {
				for (SavedConversation saved : file.conversations) {
					if (saved.name == null || saved.name.isBlank()) {
						continue;
					}
					List<ChatMessage> messages = new ArrayList<>();
					if (saved.messages != null) {
						for (SavedMessage m : saved.messages) {
							if (m.text == null) {
								continue;
							}
							ChatMessage message = new ChatMessage(m.out, m.text, m.time, true);
							message.failure = m.failure;
							messages.add(message);
						}
					}
					Conversation conversation = new Conversation(saved.name);
					conversation.restore(messages, Math.max(0, saved.unread), saved.last, saved.pinned, saved.muted);
					data.conversations.put(saved.name.toLowerCase(Locale.ROOT), conversation);
				}
			}
			return data;
		} catch (Exception e) {
			BetterTellCore.LOGGER.warn("Could not read message history {}", path, e);
			return null;
		}
	}

	static void save(String serverKey, ConversationManager.ServerData data) {
		FileData file = new FileData();
		file.blocked.addAll(data.blocked);
		long now = System.currentTimeMillis();
		for (Conversation conversation : data.conversations.values()) {
			SavedConversation saved = new SavedConversation();
			saved.name = conversation.playerName();
			saved.unread = conversation.unread();
			saved.last = conversation.lastActivity();
			saved.pinned = conversation.pinned();
			saved.muted = conversation.muted();
			for (ChatMessage message : conversation.messages()) {
				// A message still waiting for the server's answer is saved as sent.
				SavedMessage m = new SavedMessage();
				m.out = message.outgoing;
				m.time = message.timestamp;
				m.text = message.text;
				m.failure = message.failure;
				saved.messages.add(m);
			}
			file.conversations.add(saved);
		}
		Path path = file(serverKey);
		try {
			Files.createDirectories(DIR);
			Path temp = path.resolveSibling(path.getFileName() + ".tmp");
			try (Writer writer = Files.newBufferedWriter(temp)) {
				GSON.toJson(file, writer);
			}
			Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (Exception e) {
			BetterTellCore.LOGGER.warn("Could not save message history {} ({} ms)", path, System.currentTimeMillis() - now, e);
		}
	}
}
