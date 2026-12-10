package io.github.bettertell.paper;

import io.github.bettertell.paper.ui.MessageUi;
import io.github.bettertell.paper.ui.PlatformUi;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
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
	private Mailbox mailbox;
	private UnreadBar unreadBar;
	private MessageFormat format;
	private int saveRuns;

	@Override
	public void onEnable() {
		saveDefaultConfig();
		settings = new PlayerSettings(this);
		messages = new Messages(this, settings, getConfig().getString("default-language", "auto"));
		store = new ConversationStore(this, getConfig().getInt("history-size", 100), getConfig().getBoolean("history.save", true));
		mailbox = new Mailbox(this);
		unreadBar = new UnreadBar(this);
		format = new MessageFormat(this);
		whispers = new WhisperService(this);
		ui = new PlatformUi(this);

		List<String> watched = getConfig().getBoolean("capture-vanilla-commands", true)
			? List.of("tell", "msg", "w", "whisper") : List.of();
		Bukkit.getPluginManager().registerEvents(new WhisperListener(this, watched), this);

		// Write changes every 30 seconds, off the main thread; now and then forget offline players' data.
		Bukkit.getScheduler().runTaskTimer(this, () -> {
			store.saveChanged(true);
			mailbox.save(true);
			if (++saveRuns % 20 == 0) {
				store.unloadOffline();
			}
		}, 600L, 600L);
		for (Player online : Bukkit.getOnlinePlayers()) {
			unreadBar.update(online);
		}

		BetterTellCommand command = new BetterTellCommand(this);
		getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
			event.registrar().register("bettertell", "Open the private message window", List.of("bt", "dm"), command));

		getLogger().info("BetterTell ready (" + ui.getClass().getSimpleName() + ": " + PlatformUi.KIND + ")");
	}

	@Override
	public void onDisable() {
		if (store != null) {
			store.saveChanged(false);
		}
		if (mailbox != null) {
			mailbox.save(false);
		}
	}

	/**
	 * The conversation with a player: online, already talked to, or (with offline messages on) anyone who
	 * has played here. Null if there is no such player, or it is the player themselves.
	 */
	public Conversation conversationWith(Player player, String name) {
		Player target = WhisperService.online(name);
		if (target != null) {
			return target.equals(player) ? null : store.get(player.getUniqueId(), target.getUniqueId(), target.getName());
		}
		Conversation existing = store.findByName(player.getUniqueId(), name);
		if (existing != null) {
			return existing;
		}
		OfflinePlayer known = Bukkit.getOfflinePlayerIfCached(name);
		if (getConfig().getBoolean("offline-messages.enabled", true) && known != null && known.hasPlayedBefore()
			&& known.getName() != null && !known.getUniqueId().equals(player.getUniqueId())) {
			return store.get(player.getUniqueId(), known.getUniqueId(), known.getName());
		}
		return null;
	}

	/** Opens the conversation with that player. Returns false if there is no such player. */
	public boolean openConversation(Player player, String name) {
		if (player.getName().equalsIgnoreCase(name)) {
			player.sendMessage(messages.get(player, "error.self"));
			return true;
		}
		Conversation conversation = conversationWith(player, name);
		if (conversation == null) {
			return false;
		}
		ui.openConversation(player, conversation);
		return true;
	}

	/** Marks a conversation read and updates the unread bar. */
	public void markRead(Player player, Conversation conversation) {
		store.markRead(player.getUniqueId(), conversation);
		unreadBar.update(player);
	}

	public boolean isOnline(Conversation conversation) {
		return Bukkit.getPlayer(conversation.otherId()) != null;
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

	public Mailbox mailbox() {
		return mailbox;
	}

	UnreadBar unreadBar() {
		return unreadBar;
	}

	public MessageFormat format() {
		return format;
	}
}
