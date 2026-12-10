package io.github.bettertell.paper;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Texts in English, Portuguese and Spanish (lang/*.json, MiniMessage format). */
public final class Messages {
	private final Map<String, Map<String, String>> tables = new HashMap<>();
	private final PlayerSettings settings;
	private final String defaultLanguage;

	public Messages(BetterTellPlugin plugin, PlayerSettings settings, String defaultLanguage) {
		this.settings = settings;
		this.defaultLanguage = PlayerSettings.LANGUAGES.contains(defaultLanguage) ? defaultLanguage : "auto";
		for (String language : new String[]{"en", "pt", "es"}) {
			Map<String, String> table = new HashMap<>();
			try (InputStream in = plugin.getResource("lang/" + language + ".json")) {
				if (in != null) {
					JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
					json.entrySet().forEach(e -> table.put(e.getKey(), e.getValue().getAsString()));
				}
			} catch (Exception e) {
				plugin.getLogger().warning("Could not read lang/" + language + ".json: " + e);
			}
			tables.put(language, table);
		}
	}

	/** The language the player sees: their own choice, else the server default, else their game language. */
	public String languageOf(Player player) {
		String chosen = settings.language(player);
		if (chosen == null || chosen.equals("auto")) {
			chosen = defaultLanguage;
		}
		if (!chosen.equals("auto")) {
			return chosen;
		}
		String game = player.locale().getLanguage().toLowerCase(Locale.ROOT);
		return game.equals("pt") || game.equals("es") ? game : "en";
	}

	/** The player's own setting as shown on the language button. */
	public Component languageName(Player player) {
		String chosen = settings.language(player);
		return switch (chosen == null ? "auto" : chosen) {
			case "en" -> Component.text("English");
			case "pt" -> Component.text("Português");
			case "es" -> Component.text("Español");
			default -> get(player, "language.auto");
		};
	}

	/** A colour's name in the player's language, drawn in that colour. */
	public Component colorName(Player player, String color) {
		return get(player, "color." + color).color(net.kyori.adventure.text.format.NamedTextColor.NAMES.valueOr(color,
			net.kyori.adventure.text.format.NamedTextColor.GREEN));
	}

	public String raw(Player player, String key) {
		String language = languageOf(player);
		String text = tables.getOrDefault(language, Map.of()).get(key);
		if (text == null) {
			text = tables.get("en").getOrDefault(key, key);
		}
		return text;
	}

	public Component get(Player player, String key, TagResolver... placeholders) {
		return MiniMessage.miniMessage().deserialize(raw(player, key), placeholders);
	}

	/** A placeholder whose value is inserted as plain text (player names and messages are never parsed as tags). */
	public static TagResolver text(String name, String value) {
		return Placeholder.unparsed(name, value);
	}

	public static TagResolver component(String name, Component value) {
		return Placeholder.component(name, value);
	}
}
