package io.github.bettertell.paper;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.List;

/** Sends private messages, records them, keeps mail for offline players and alerts the recipient. */
public final class WhisperService {
	private static final int ACTION_BAR_LENGTH = 60;

	private final BetterTellPlugin plugin;

	WhisperService(BetterTellPlugin plugin) {
		this.plugin = plugin;
	}

	/** The online player with that name (any capitalisation), or null. */
	static Player online(String name) {
		Player exact = Bukkit.getPlayerExact(name);
		if (exact != null) {
			return exact;
		}
		for (Player player : Bukkit.getOnlinePlayers()) {
			if (player.getName().equalsIgnoreCase(name)) {
				return player;
			}
		}
		return null;
	}

	/**
	 * Sends a message typed in the window. It goes through the server's own /tell command, so other
	 * plugins (social spy, custom formats) still apply. An offline player gets it as mail when they join.
	 */
	public void send(Player from, String targetName, String text) {
		String clean = text.strip();
		if (clean.isEmpty()) {
			return;
		}
		Player to = online(targetName);
		if (to == null) {
			offline(from, targetName, clean, true);
			return;
		}
		if (to.equals(from)) {
			from.sendMessage(plugin.messages().get(from, "error.self"));
			return;
		}
		if (refusedByBlock(from, to.getUniqueId(), to.getName(), clean)) {
			return;
		}
		from.performCommand(plugin.sendCommand() + " " + to.getName() + " " + clean);
		recorded(from, to, clean);
	}

	/**
	 * A whisper typed as a command (/tell, /msg...). Returns true when the command must be cancelled: the
	 * message was blocked, or kept as mail for an offline player.
	 */
	boolean intercept(Player from, String targetName, String text) {
		Player to = online(targetName);
		if (to == null) {
			return offline(from, targetName, text, false);
		}
		if (to.equals(from)) {
			return false;
		}
		if (refusedByBlock(from, to.getUniqueId(), to.getName(), text)) {
			return true;
		}
		recorded(from, to, text);
		return false;
	}

	/** Blocks go both ways: you cannot message someone you blocked, nor someone who blocked you. */
	private boolean refusedByBlock(Player from, java.util.UUID toId, String toName, String text) {
		ConversationStore store = plugin.store();
		String key = store.isBlocked(from.getUniqueId(), toId) ? "error.you-blocked"
			: store.isBlocked(toId, from.getUniqueId()) ? "error.cannot-message" : null;
		if (key == null) {
			return false;
		}
		store.recordOutgoing(from.getUniqueId(), toId, toName, text, Conversation.Status.FAILED);
		from.sendMessage(plugin.messages().get(from, key, Messages.text("player", toName)));
		return true;
	}

	/** Returns true when the message was kept as mail (so a command must not run and fail). */
	private boolean offline(Player from, String targetName, String text, boolean fromWindow) {
		OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(targetName);
		boolean mailOn = plugin.getConfig().getBoolean("offline-messages.enabled", true);
		if (mailOn && target != null && target.hasPlayedBefore() && target.getName() != null
			&& !target.getUniqueId().equals(from.getUniqueId())) {
			String toName = target.getName();
			if (refusedByBlock(from, target.getUniqueId(), toName, text)) {
				return true;
			}
			int max = plugin.getConfig().getInt("offline-messages.max-per-player", 50);
			if (plugin.mailbox().count(target.getUniqueId()) >= max) {
				plugin.store().recordOutgoing(from.getUniqueId(), target.getUniqueId(), toName, text, Conversation.Status.FAILED);
				from.sendMessage(plugin.messages().get(from, "error.mailbox-full", Messages.text("player", toName)));
				return true;
			}
			Conversation.Message message = plugin.store().recordOutgoing(from.getUniqueId(), target.getUniqueId(), toName, text, Conversation.Status.QUEUED);
			plugin.mailbox().add(target.getUniqueId(), from.getUniqueId(), from.getName(), text, message.timestamp());
			from.sendMessage(plugin.messages().get(from, "mail.queued", Messages.text("player", toName)));
			return true;
		}
		plugin.store().recordFailed(from.getUniqueId(), targetName, text);
		if (fromWindow) {
			from.sendMessage(plugin.messages().get(from, "error.offline", Messages.text("player", targetName)));
		}
		return false;
	}

	/** Hands a player the mail that waited for them, and tells the senders it arrived. */
	void deliverMail(Player to) {
		List<Mailbox.Mail> mail = plugin.mailbox().take(to.getUniqueId());
		if (mail.isEmpty()) {
			plugin.unreadBar().update(to); // unread messages saved from before still show
			return;
		}
		ConversationStore store = plugin.store();
		int delivered = 0;
		for (Mailbox.Mail m : mail) {
			if (store.isBlocked(to.getUniqueId(), m.from())) {
				store.settleQueued(m.from(), to.getUniqueId(), m.text(), m.time(), Conversation.Status.FAILED);
				continue;
			}
			store.recordIncoming(to.getUniqueId(), m.from(), m.fromName(), m.text(), m.time());
			store.settleQueued(m.from(), to.getUniqueId(), m.text(), m.time(), Conversation.Status.SENT);
			delivered++;
			Player sender = Bukkit.getPlayer(m.from());
			if (sender != null) {
				sender.sendMessage(plugin.messages().get(sender, "mail.delivered", Messages.text("player", to.getName())));
			}
		}
		if (delivered > 0) {
			Component button = plugin.messages().get(to, "open-button")
				.clickEvent(ClickEvent.runCommand("/bettertell"))
				.hoverEvent(HoverEvent.showText(plugin.messages().get(to, "mail.open-hover")));
			to.sendMessage(plugin.messages().get(to, delivered == 1 ? "mail.received-one" : "mail.received-many",
				Messages.text("count", String.valueOf(delivered))).append(Component.space()).append(button));
			if (plugin.settings().alerts(to) && plugin.getConfig().getBoolean("notify.sound", true)) {
				to.playSound(Sound.sound(Key.key("minecraft", "block.note_block.pling"), Sound.Source.PLAYER, 0.6f, 1.8f));
			}
		}
		plugin.unreadBar().update(to);
	}

	/** Records a delivered whisper and alerts the recipient (unless they muted the sender or turned alerts off). */
	public void recorded(Player from, Player to, String text) {
		// Windows (dialogs, books) are snapshots, so a new message always counts as unread and alerts.
		plugin.store().record(from.getUniqueId(), from.getName(), to.getUniqueId(), to.getName(), text, System.currentTimeMillis(), true);
		plugin.unreadBar().update(to);
		Conversation onTheirSide = plugin.store().get(to.getUniqueId(), from.getUniqueId(), from.getName());
		if (!plugin.settings().alerts(to) || onTheirSide.muted()) {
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
