package io.github.bettertell.paper;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/** Per-player choices, stored on the player itself so they survive restarts. */
public final class PlayerSettings {
	public static final List<String> LANGUAGES = List.of("auto", "en", "pt", "es");

	private final NamespacedKey languageKey;
	private final NamespacedKey alertsKey;

	public PlayerSettings(BetterTellPlugin plugin) {
		this.languageKey = new NamespacedKey(plugin, "language");
		this.alertsKey = new NamespacedKey(plugin, "alerts");
	}

	public String language(Player player) {
		String value = player.getPersistentDataContainer().get(languageKey, PersistentDataType.STRING);
		return value != null && LANGUAGES.contains(value) ? value : null;
	}

	public void setLanguage(Player player, String language) {
		player.getPersistentDataContainer().set(languageKey, PersistentDataType.STRING, language);
	}

	public boolean alerts(Player player) {
		Byte value = player.getPersistentDataContainer().get(alertsKey, PersistentDataType.BYTE);
		return value == null || value != 0;
	}

	public void setAlerts(Player player, boolean on) {
		player.getPersistentDataContainer().set(alertsKey, PersistentDataType.BYTE, (byte) (on ? 1 : 0));
	}
}
