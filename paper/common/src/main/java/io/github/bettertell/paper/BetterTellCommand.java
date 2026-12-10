package io.github.bettertell.paper;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** /bettertell [player] and /bettertell lang &lt;auto|en|pt|es&gt;. */
final class BetterTellCommand implements BasicCommand {
	private static final Pattern VALID_NAME = Pattern.compile("^[.*]?[A-Za-z0-9_]{1,16}$");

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
		if (args[0].equalsIgnoreCase("lang") || args[0].equalsIgnoreCase("idioma")) {
			String language = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
			if (!PlayerSettings.LANGUAGES.contains(language)) {
				player.sendMessage(messages.get(player, "command.usage"));
				return;
			}
			plugin.settings().setLanguage(player, language);
			player.sendMessage(messages.get(player, "command.language-set", Messages.component("language", messages.languageName(player))));
			return;
		}
		if (!plugin.openConversation(player, args[0])) {
			player.sendMessage(VALID_NAME.matcher(args[0]).matches()
				? messages.get(player, "error.offline", Messages.text("player", args[0]))
				: messages.get(player, "error.unknown-player"));
		}
	}

	@Override
	public Collection<String> suggest(CommandSourceStack source, String[] args) {
		List<String> out = new ArrayList<>();
		if (args.length <= 1) {
			String typed = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
			for (Player online : Bukkit.getOnlinePlayers()) {
				if (online.getName().toLowerCase(Locale.ROOT).startsWith(typed)) {
					out.add(online.getName());
				}
			}
			if ("lang".startsWith(typed)) {
				out.add("lang");
			}
		} else if (args.length == 2 && args[0].equalsIgnoreCase("lang")) {
			for (String language : PlayerSettings.LANGUAGES) {
				if (language.startsWith(args[1].toLowerCase(Locale.ROOT))) {
					out.add(language);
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
