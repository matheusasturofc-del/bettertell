package io.github.bettertell.paper;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Sends private messages, records them and alerts the recipient. */
public final class WhisperService {
	private static final int ACTION_BAR_LENGTH = 60;

	private final BetterTellPlugin plugin;

	WhisperService(BetterTellPlugin plugin) {
		this.plugin = plugin;
	}

	/**
	 * Sends a message typed in the window. It goes through the server's own /tell command, so other
	 * plugins (ignore lists, social spy, custom formats) still apply.
	 *
	 * @return false when the target is not online
	 */
	public boolean send(Player from, String targetName, String text) {
		Player to = Bukkit.getPlayerExact(targetName);
		if (to == null) {
			String failed = text.strip();
			if (!failed.isEmpty()) {
				plugin.store().recordFailed(from.getUniqueId(), targetName, failed);
			}
			from.sendMessage(plugin.messages().get(from, "error.offline", Messages.text("player", targetName)));
			return false;
		}
		if (to.equals(from)) {
			from.sendMessage(plugin.messages().get(from, "error.self"));
			return false;
		}
		String clean = text.strip();
		if (clean.isEmpty()) {
			return true;
		}
		from.performCommand(plugin.sendCommand() + " " + to.getName() + " " + clean);
		recorded(from, to, clean);
		return true;
	}

	/** Records a whisper (sent from the window or seen in a vanilla command) and alerts the recipient. */
	public void recorded(Player from, Player to, String text) {
		// Windows (dialogs, books) are snapshots, so a new message always counts as unread and alerts.
		plugin.store().record(from.getUniqueId(), from.getName(), to.getUniqueId(), to.getName(), text, true);
		if (!plugin.settings().alerts(to)) {
			return;
		}
		Messages messages = plugin.messages();
		if (plugin.getConfig().getBoolean("notify.sound", true)) {
			to.playSound(Sound.sound(Key.key("minecraft", "block.note_block.pling"), Sound.Source.PLAYER, 0.6f, 1.8f));
		}
		if (plugin.getConfig().getBoolean("notify.action-bar", true)) {
			String preview = text.length() > ACTION_BAR_LENGTH ? text.substring(0, ACTION_BAR_LENGTH) + "..." : text;
			to.sendActionBar(messages.get(to, "action-bar", Messages.text("player", from.getName()), Messages.text("message", preview)));
		}
		if (plugin.getConfig().getBoolean("notify.chat-button", true)) {
			Component button = messages.get(to, "open-button")
				.clickEvent(ClickEvent.runCommand("/bettertell " + from.getName()))
				.hoverEvent(HoverEvent.showText(messages.get(to, "open-button-hover", Messages.text("player", from.getName()))));
			// Next tick, so it shows under the whisper itself.
			Bukkit.getScheduler().runTask(plugin, () -> {
				if (to.isOnline()) {
					to.sendMessage(button);
				}
			});
		}
	}
}
