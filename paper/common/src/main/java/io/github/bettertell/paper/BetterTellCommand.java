package io.github.bettertell.paper;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * /bettertell [player], plus: lang, search, pin, mute, block, unblock, blocked and color (each with a
 * Portuguese alias). The windows' buttons and book links use these too.
 */
final class BetterTellCommand implements BasicCommand {
	private static final Pattern VALID_NAME = Pattern.compile("^[.*]?[A-Za-z0-9_]{1,16}$");
	/** Alias to subcommand. */
	private static final Map<String, String> SUBCOMMANDS = Map.ofEntries(
		Map.entry("lang", "lang"), Map.entry("idioma", "lang"),
		Map.entry("search", "search"), Map.entry("buscar", "search"),
		Map.entry("pin", "pin"), Map.entry("fixar", "pin"),
		Map.entry("mute", "mute"), Map.entry("silenciar", "mute"),
		Map.entry("block", "block"), Map.entry("bloquear", "block"),
		Map.entry("unblock", "unblock"), Map.entry("desbloquear", "unblock"),
		Map.entry("blocked", "blocked"), Map.entry("bloqueados", "blocked"),
		Map.entry("color", "color"), Map.entry("cor", "color"));
	private static final List<String> WITH_PLAYER = List.of("pin", "mute", "block", "unblock");

	private final BetterTellPlugin plugin;

	BetterTellCommand(BetterTellPlugin plugin) {
		this.plugin = plugin;
	}

	@Override
	public void execute(CommandSourceStack source, String[] args) {
		if (!(source.getExecutor() instanceof Player player)) {
			source.getSender().sendMessage("BetterTell: only players can open the message window.");
			return;
		}
		Messages messages = plugin.messages();
		if (args.length == 0) {
			plugin.ui().openList(player);
			return;
		}
		String sub = SUBCOMMANDS.get(args[0].toLowerCase(Locale.ROOT));
		// A player who happens to be called "pin" can still be opened: a bare subcommand needs its argument.
		if (sub != null && (args.length > 1 || sub.equals("blocked") || sub.equals("color"))) {
			run(player, sub, Arrays.copyOfRange(args, 1, args.length));
			return;
		}
		if (sub != null && !sub.equals("lang") && !sub.equals("search")
			&& plugin.openConversation(player, args[0])) {
			return;
		}
		if (sub != null) {
			player.sendMessage(messages.get(player, "command.usage"));
			return;
		}
		if (!plugin.openConversation(player, args[0])) {
			player.sendMessage(VALID_NAME.matcher(args[0]).matches()
				? messages.get(player, "error.unknown-offline", Messages.text("player", args[0]))
				: messages.get(player, "error.unknown-player"));
		}
	}

	private void run(Player player, String sub, String[] rest) {
		Messages messages = plugin.messages();
		ConversationStore store = plugin.store();
		switch (sub) {
			case "lang" -> {
				String language = rest[0].toLowerCase(Locale.ROOT);
				if (!PlayerSettings.LANGUAGES.contains(language)) {
					player.sendMessage(messages.get(player, "command.usage"));
					return;
				}
				plugin.settings().setLanguage(player, language);
				player.sendMessage(messages.get(player, "command.language-set", Messages.component("language", messages.languageName(player))));
			}
			case "search" -> plugin.ui().openSearch(player, String.join(" ", rest));
			case "blocked" -> plugin.ui().openBlocked(player);
			case "color" -> {
				String color = rest.length > 0 ? rest[0].toLowerCase(Locale.ROOT) : plugin.settings().nextColor(player);
				if (!PlayerSettings.COLORS.contains(color)) {
					player.sendMessage(messages.get(player, "command.usage"));
					return;
				}
				plugin.settings().setColor(player, color);
				player.sendMessage(messages.get(player, "command.color-set",
					Messages.component("color", messages.colorName(player, color))));
			}
			default -> {
				Conversation conversation = plugin.conversationWith(player, rest[0]);
				if (conversation == null) {
					player.sendMessage(messages.get(player, "error.unknown-offline", Messages.text("player", rest[0])));
					return;
				}
				String name = conversation.otherName();
				switch (sub) {
					case "pin" -> {
						store.setPinned(player.getUniqueId(), conversation, !conversation.pinned());
						player.sendMessage(messages.get(player, conversation.pinned() ? "command.pinned" : "command.unpinned", Messages.text("player", name)));
					}
					case "mute" -> {
						store.setMuted(player.getUniqueId(), conversation, !conversation.muted());
						player.sendMessage(messages.get(player, conversation.muted() ? "command.muted" : "command.unmuted", Messages.text("player", name)));
					}
					case "block", "unblock" -> {
						boolean block = sub.equals("block");
						store.setBlocked(player.getUniqueId(), conversation.otherId(), block);
						player.sendMessage(messages.get(player, block ? "command.blocked" : "command.unblocked", Messages.text("player", name)));
					}
					default -> {
					}
				}
				plugin.ui().openConversation(player, conversation);
			}
		}
	}

	@Override
	public Collection<String> suggest(CommandSourceStack source, String[] args) {
		List<String> out = new ArrayList<>();
		String typed = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
		if (args.length <= 1) {
			for (Player online : Bukkit.getOnlinePlayers()) {
				if (online.getName().toLowerCase(Locale.ROOT).startsWith(typed)) {
					out.add(online.getName());
				}
			}
			for (String alias : SUBCOMMANDS.keySet()) {
				if (alias.startsWith(typed)) {
					out.add(alias);
				}
			}
			return out;
		}
		String sub = SUBCOMMANDS.get(args[0].toLowerCase(Locale.ROOT));
		if (args.length == 2 && "lang".equals(sub)) {
			PlayerSettings.LANGUAGES.stream().filter(l -> l.startsWith(typed)).forEach(out::add);
		} else if (args.length == 2 && "color".equals(sub)) {
			PlayerSettings.COLORS.stream().filter(c -> c.startsWith(typed)).forEach(out::add);
		} else if (args.length == 2 && WITH_PLAYER.contains(sub) && source.getExecutor() instanceof Player player) {
			for (Conversation conversation : plugin.store().list(player.getUniqueId())) {
				if (conversation.otherName().toLowerCase(Locale.ROOT).startsWith(typed)) {
					out.add(conversation.otherName());
				}
			}
			for (Player online : Bukkit.getOnlinePlayers()) {
				if (online.getName().toLowerCase(Locale.ROOT).startsWith(typed) && !out.contains(online.getName())) {
					out.add(online.getName());
				}
			}
		}
		return out;
	}

	@Override
	public String permission() {
		return "bettertell.use";
	}
}
