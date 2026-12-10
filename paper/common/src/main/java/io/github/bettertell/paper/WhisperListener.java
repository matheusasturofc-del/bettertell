package io.github.bettertell.paper;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;
import java.util.Locale;

/**
 * Notices whispers sent with /tell, /msg, /w and /whisper: records them, enforces blocks and keeps
 * mail for offline players. Also hands out mail and the unread bar when players join.
 */
final class WhisperListener implements Listener {
	private final BetterTellPlugin plugin;
	private final List<String> commands;

	WhisperListener(BetterTellPlugin plugin, List<String> commands) {
		this.plugin = plugin;
		this.commands = commands.stream().map(c -> c.toLowerCase(Locale.ROOT).replaceFirst("^/", "")).toList();
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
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
		String text = parts[2].strip();
		if (text.isEmpty()) {
			return;
		}
		if (plugin.whispers().intercept(event.getPlayer(), parts[1], text)) {
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		// A moment later, so the messages show after the join messages.
		plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
			if (event.getPlayer().isOnline()) {
				plugin.whispers().deliverMail(event.getPlayer());
			}
		}, 40L);
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		plugin.unreadBar().remove(event.getPlayer());
	}
}
