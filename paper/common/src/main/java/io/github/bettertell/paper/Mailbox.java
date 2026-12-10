package io.github.bettertell.paper;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.bukkit.Bukkit;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** Messages for players who are offline, delivered when they join. Kept in plugins/BetterTell/mailbox.json. */
public final class Mailbox {
	private static final Gson GSON = new Gson();
	private static final Type TYPE = new TypeToken<Map<String, List<Mail>>>() { }.getType();

	public static final class Mail {
		String from;
		String fromName;
		String text;
		long time;

		Mail() {
		}

		Mail(UUID from, String fromName, String text, long time) {
			this.from = from.toString();
			this.fromName = fromName;
			this.text = text;
			this.time = time;
		}

		public UUID from() {
			return UUID.fromString(from);
		}

		public String fromName() {
			return fromName;
		}

		public String text() {
			return text;
		}

		public long time() {
			return time;
		}
	}

	private final BetterTellPlugin plugin;
	private final Path file;
	private final Map<String, List<Mail>> waiting = new HashMap<>();
	private boolean dirty;

	Mailbox(BetterTellPlugin plugin) {
		this.plugin = plugin;
		this.file = plugin.getDataFolder().toPath().resolve("mailbox.json");
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				Map<String, List<Mail>> saved = GSON.fromJson(reader, TYPE);
				if (saved != null) {
					waiting.putAll(saved);
				}
			} catch (Exception e) {
				plugin.getLogger().log(Level.WARNING, "Could not read " + file, e);
			}
		}
	}

	public int count(UUID to) {
		return waiting.getOrDefault(to.toString(), List.of()).size();
	}

	public void add(UUID to, UUID from, String fromName, String text, long time) {
		waiting.computeIfAbsent(to.toString(), k -> new ArrayList<>()).add(new Mail(from, fromName, text, time));
		dirty = true;
	}

	/** Takes everything waiting for a player. */
	public List<Mail> take(UUID to) {
		List<Mail> mail = waiting.remove(to.toString());
		if (mail != null) {
			dirty = true;
		}
		return mail == null ? List.of() : mail;
	}

	public void save(boolean async) {
		if (!dirty) {
			return;
		}
		dirty = false;
		String json = GSON.toJson(waiting, TYPE);
		Runnable write = () -> {
			try {
				Files.createDirectories(file.getParent());
				Path temp = file.resolveSibling("mailbox.json.tmp");
				try (Writer writer = Files.newBufferedWriter(temp)) {
					writer.write(json);
				}
				Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (IOException e) {
				plugin.getLogger().log(Level.WARNING, "Could not save " + file, e);
			}
		};
		if (async) {
			Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
		} else {
			write.run();
		}
	}
}
