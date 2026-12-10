package io.github.bettertell;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.Map;

/**
 * Texts of the mod. By default they follow the game's language; the language button in the
 * window can pin them to English, Portuguese or Spanish instead.
 */
public final class Lang {
	/** "auto" follows the game; the others are the languages the window can be switched to. */
	public static final List<String> CHOICES = List.of("auto", "en_us", "pt_br", "es_es");

	private static final Map<String, Map<String, String>> LOADED = new HashMap<>();

	private Lang() {
	}

	public static Component tr(String key, Object... args) {
		String language = BetterTellConfig.get().language;
		if (language == null || language.equals("auto")) {
			return Component.translatable(key, args);
		}
		String pattern = table(language).getOrDefault(key, table("en_us").getOrDefault(key, key));
		Object[] plain = new Object[args.length];
		for (int i = 0; i < args.length; i++) {
			plain[i] = args[i] instanceof Component component ? component.getString() : args[i];
		}
		try {
			return Component.literal(String.format(pattern, plain));
		} catch (IllegalFormatException e) {
			return Component.literal(pattern);
		}
	}

	/** The language after the current one, wrapping round to "auto". */
	public static String next(String current) {
		int index = CHOICES.indexOf(current);
		return CHOICES.get((index + 1) % CHOICES.size());
	}

	/** How a choice is named on the language button, always in that language itself. */
	public static Component displayName(String choice) {
		return switch (choice) {
			case "en_us" -> Component.literal("English");
			case "pt_br" -> Component.literal("Português");
			case "es_es" -> Component.literal("Español");
			default -> tr("bettertell.language.auto");
		};
	}

	private static Map<String, String> table(String language) {
		return LOADED.computeIfAbsent(language, Lang::load);
	}

	private static Map<String, String> load(String language) {
		Map<String, String> map = new HashMap<>();
		String path = "/assets/" + BetterTellClient.MOD_ID + "/lang/" + language + ".json";
		try (InputStream in = Lang.class.getResourceAsStream(path)) {
			if (in == null) {
				return map;
			}
			JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			json.entrySet().forEach(e -> map.put(e.getKey(), e.getValue().getAsString()));
		} catch (Exception e) {
			BetterTellClient.LOGGER.warn("Could not read {}", path, e);
		}
		return map;
	}
}
