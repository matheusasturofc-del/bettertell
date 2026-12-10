package io.github.bettertell.paper;

import io.github.bettertell.paper.ui.MessageUi;
import io.github.bettertell.paper.ui.PlatformUi;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/** BetterTell for Paper: private messages in a native window, with nothing to install on the client. */
public final class BetterTellPlugin extends JavaPlugin {
	private PlayerSettings settings;
	private Messages messages;
	private ConversationStore store;
	private WhisperService whispers;
	private MessageUi ui;

	@Override
	public void onEnable() {
		saveDefaultConfig();
		settings = new PlayerSettings(this);
		messages = new Messages(this, settings, getConfig().getString("default-language", "auto"));
		store = new ConversationStore(getConfig().getInt("history-size", 100));
		whispers = new WhisperService(this);
		ui = new PlatformUi(this);

		if (getConfig().getBoolean("capture-vanilla-commands", true)) {
			Bukkit.getPluginManager().registerEvents(new WhisperListener(this, List.of("tell", "msg", "w", "whisper")), this);
		}

		BetterTellCommand command = new BetterTellCommand(this);
		getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
			event.registrar().register("bettertell", "Open the private message window", List.of("bt", "dm"), command));

		getLogger().info("BetterTell ready (" + ui.getClass().getSimpleName() + ": " + PlatformUi.KIND + ")");
	}

	/** Opens the conversation with that player. Returns false if there is none and they are offline. */
	public boolean openConversation(Player player, String name) {
		Player target = Bukkit.getPlayerExact(name);
		if (target == null) {
			for (Player online : Bukkit.getOnlinePlayers()) {
				if (online.getName().equalsIgnoreCase(name)) {
					target = online;
				}
			}
		}
		Conversation conversation;
		if (target != null) {
			if (target.equals(player)) {
				player.sendMessage(messages.get(player, "error.self"));
				return true;
			}
			conversation = store.get(player.getUniqueId(), target.getUniqueId(), target.getName());
		} else {
			conversation = store.findByName(player.getUniqueId(), name);
			if (conversation == null) {
				return false;
			}
		}
		ui.openConversation(player, conversation);
		return true;
	}

	/** Command used to deliver messages typed in the window. */
	String sendCommand() {
		return getConfig().getString("send-command", "tell").replaceFirst("^/", "");
	}

	public PlayerSettings settings() {
		return settings;
	}

	public Messages messages() {
		return messages;
	}

	public ConversationStore store() {
		return store;
	}

	public WhisperService whispers() {
		return whispers;
	}

	public MessageUi ui() {
		return ui;
	}
}
