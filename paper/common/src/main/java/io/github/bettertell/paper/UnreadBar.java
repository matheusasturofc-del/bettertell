package io.github.bettertell.paper;

import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A boss bar with the number of unread messages, shown until the player reads them. */
final class UnreadBar {
	private final BetterTellPlugin plugin;
	private final Map<UUID, BossBar> bars = new HashMap<>();

	UnreadBar(BetterTellPlugin plugin) {
		this.plugin = plugin;
	}

	void update(Player player) {
		int unread = plugin.store().totalUnread(player.getUniqueId());
		boolean show = unread > 0 && plugin.getConfig().getBoolean("notify.unread-bossbar", true) && plugin.settings().alerts(player);
		BossBar bar = bars.get(player.getUniqueId());
		if (!show) {
			if (bar != null) {
				player.hideBossBar(bar);
				bars.remove(player.getUniqueId());
			}
			return;
		}
		var title = plugin.messages().get(player, unread == 1 ? "bossbar.one" : "bossbar.many",
			Messages.text("count", String.valueOf(unread)));
		if (bar == null) {
			bar = BossBar.bossBar(title, 1f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
			bars.put(player.getUniqueId(), bar);
			player.showBossBar(bar);
		} else {
			bar.name(title);
		}
	}

	void remove(Player player) {
		BossBar bar = bars.remove(player.getUniqueId());
		if (bar != null) {
			player.hideBossBar(bar);
		}
	}
}
