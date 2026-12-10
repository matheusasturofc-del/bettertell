package io.github.bettertell.paper;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.List;
import java.util.Locale;

/** Notices whispers sent with the vanilla /tell, /msg, /w and /whisper commands. */
final class WhisperListener implements Listener {
	private final BetterTellPlugin plugin;
	private final List<String> commands;

	WhisperListener(BetterTellPlugin plugin, List<String> commands) {
		this.plugin = plugin;
		this.commands = commands.stream().map(c -> c.toLowerCase(Locale.ROOT).replaceFirst("^/", "")).toList();
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onCommand(PlayerCommandPreprocessEvent event) {
		String line = event.getMessage();
		if (!line.startsWith("/")) {
			return;
		}
		String[] parts = line.substring(1).split("\\s+", 3);
		if (parts.length < 3) {
			return;
		}
		String command = parts[0].toLowerCase(Locale.ROOT);
		int colon = command.indexOf(':');
		if (colon >= 0) {
			command = command.substring(colon + 1);
		}
		if (!commands.contains(command) || parts[1].startsWith("@")) {
			return;
		}
		Player from = event.getPlayer();
		Player to = Bukkit.getPlayerExact(parts[1]);
		String text = parts[2].strip();
		if (text.isEmpty()) {
			return;
		}
		if (to == null) {
			// The game answers with its own error; the conversation shows the message as not delivered.
			plugin.store().recordFailed(from.getUniqueId(), parts[1], text);
			return;
		}
		if (to.equals(from)) {
			return;
		}
		plugin.whispers().recorded(from, to, text);
	}
}
