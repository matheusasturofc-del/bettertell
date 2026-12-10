package io.github.bettertell;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Small JSON config stored in config/bettertell.json. */
public final class BetterTellConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bettertell.json");

	/** Command used to send messages ("tell", "msg", "w", "m"...). */
	public String command = "tell";
	/** Keep private messages out of the normal chat window. */
	public boolean hideInChat = false;
	/** Show a toast when a private message arrives. */
	public boolean toasts = true;
	/** Play a sound when a private message arrives. */
	public boolean sound = true;
	/** Language of the window: "auto" follows the game, or "en_us", "pt_br", "es_es". */
	public String language = "auto";
	/** Colours of the window: "light" (classic inventory grey), "dark" or "ocean". */
	public String theme = "light";
	/** Colour of your own message bubbles: green, blue, purple, orange, pink, cyan, red or gold. */
	public String bubbleColor = "green";
	/** Keep conversations in config/bettertell/history so they survive closing the game. */
	public boolean saveHistory = true;
	/** Show the number of unread messages in a corner of the screen. */
	public boolean hudCounter = true;

	private static BetterTellConfig instance;

	public static BetterTellConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static BetterTellConfig load() {
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE)) {
				BetterTellConfig cfg = GSON.fromJson(reader, BetterTellConfig.class);
				if (cfg != null) {
					if (cfg.command == null || cfg.command.isBlank()) {
						cfg.command = "tell";
					}
					cfg.command = cfg.command.trim().replaceFirst("^/", "");
					if (cfg.language == null || !Lang.CHOICES.contains(cfg.language)) {
						cfg.language = "auto";
					}
					if (!io.github.bettertell.gui.Theme.NAMES.contains(cfg.theme)) {
						cfg.theme = "light";
					}
					if (!io.github.bettertell.gui.BubbleColor.NAMES.contains(cfg.bubbleColor)) {
						cfg.bubbleColor = "green";
					}
					return cfg;
				}
			} catch (Exception e) {
				BetterTellCore.LOGGER.warn("Could not read {}, using defaults", FILE, e);
			}
		}
		BetterTellConfig cfg = new BetterTellConfig();
		cfg.save();
		return cfg;
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer writer = Files.newBufferedWriter(FILE)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			BetterTellCore.LOGGER.warn("Could not save {}", FILE, e);
		}
	}
}
