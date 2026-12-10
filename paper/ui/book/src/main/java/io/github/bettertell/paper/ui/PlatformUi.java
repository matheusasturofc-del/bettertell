package io.github.bettertell.paper.ui;

import io.github.bettertell.paper.BetterTellPlugin;
import io.github.bettertell.paper.Conversation;
import io.github.bettertell.paper.ConversationStore;
import io.github.bettertell.paper.MessageFormat;
import io.github.bettertell.paper.Messages;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The window as a written book, for versions without dialogs (before 1.21.6). Page one holds the
 * buttons and the newest messages; older messages follow on the next pages. Book links run
 * /bettertell subcommands.
 */
public final class PlatformUi implements MessageUi {
	public static final String KIND = "book";

	/** A book page shows about 14 lines of about 19 characters. */
	private static final int PAGE_LINES = 14;
	private static final int LINE_CHARS = 19;
	private static final int ROWS_PER_PAGE = 11;
	private static final int SEARCH_RESULTS = 30;

	private final BetterTellPlugin plugin;

	public PlatformUi(BetterTellPlugin plugin) {
		this.plugin = plugin;
	}

	@Override
	public void openList(Player player) {
		Messages m = plugin.messages();
		List<Conversation> conversations = plugin.store().list(player.getUniqueId());
		List<Component> pages = new ArrayList<>();

		List<Component> rows = new ArrayList<>();
		for (Conversation conversation : conversations) {
			boolean online = plugin.isOnline(conversation);
			Component line = Component.text("▶ ", online ? NamedTextColor.DARK_GREEN : NamedTextColor.DARK_GRAY);
			if (conversation.pinned()) {
				line = line.append(Component.text("★", NamedTextColor.GOLD));
			}
			line = line.append(Component.text(conversation.otherName(), NamedTextColor.BLACK));
			if (conversation.unread() > 0) {
				line = line.append(Component.text(" (" + conversation.unread() + ")", NamedTextColor.DARK_RED));
			}
			if (plugin.store().isBlocked(player.getUniqueId(), conversation.otherId())) {
				line = line.append(Component.text(" ⊘", NamedTextColor.DARK_RED));
			}
			rows.add(line
				.clickEvent(ClickEvent.runCommand("/bettertell " + conversation.otherName()))
				.hoverEvent(HoverEvent.showText(m.get(player, online ? "list.online-tooltip" : "list.offline-tooltip"))));
		}
		Component footer = Component.text()
			.append(m.get(player, conversations.isEmpty() ? "list.empty" : "book.new-hint").colorIfAbsent(NamedTextColor.DARK_GRAY))
			.append(Component.newline())
			.append(m.get(player, "book.search-hint").colorIfAbsent(NamedTextColor.DARK_GRAY))
			.build();
		addRowPages(pages, m.get(player, "book.list-header"), rows, footer);

		// Players on the server that have no conversation yet: click one to start
		List<Component> people = new ArrayList<>();
		for (Player online : MessageUi.onlinePlayers(player)) {
			if (conversations.stream().noneMatch(c -> c.otherId().equals(online.getUniqueId()))) {
				people.add(Component.text("+ ", NamedTextColor.DARK_GREEN)
					.append(Component.text(online.getName(), NamedTextColor.BLACK))
					.clickEvent(ClickEvent.runCommand("/bettertell " + online.getName()))
					.hoverEvent(HoverEvent.showText(m.get(player, "list.person-tooltip", Messages.text("player", online.getName())))));
			}
		}
		if (!people.isEmpty() || MessageUi.onlinePlayers(player).isEmpty()) {
			addRowPages(pages, m.get(player, "book.people-header"), people,
				people.isEmpty() ? m.get(player, "list.people-none").colorIfAbsent(NamedTextColor.DARK_GRAY) : null);
		}

		// Settings page: colour and blocked players
		pages.add(Component.text()
			.append(m.get(player, "book.settings-header")).append(Component.newline()).append(Component.newline())
			.append(m.get(player, "button.color", Messages.component("color", m.colorName(player, plugin.settings().color(player))))
				.colorIfAbsent(NamedTextColor.BLACK)
				.clickEvent(ClickEvent.runCommand("/bettertell color"))
				.hoverEvent(HoverEvent.showText(m.get(player, "button.color-tooltip"))))
			.append(Component.newline()).append(Component.newline())
			.append(m.get(player, "button.blocked", Messages.text("count", String.valueOf(plugin.store().blocked(player.getUniqueId()).size())))
				.colorIfAbsent(NamedTextColor.BLACK)
				.clickEvent(ClickEvent.runCommand("/bettertell blocked")))
			.build());

		player.openBook(Book.book(Component.text(m.raw(player, "title")), Component.text("BetterTell"), pages));
	}

	/** Rows split over pages under a header, with an optional footer at the end. */
	private static void addRowPages(List<Component> pages, Component header, List<Component> rows, Component footer) {
		TextComponent.Builder page = Component.text().append(header).append(Component.newline());
		int onPage = 0;
		for (Component row : rows) {
			if (onPage == ROWS_PER_PAGE) {
				pages.add(page.build());
				page = Component.text().append(header).append(Component.newline());
				onPage = 0;
			}
			page.append(Component.newline()).append(row);
			onPage++;
		}
		if (footer != null) {
			page.append(Component.newline()).append(Component.newline()).append(footer);
		}
		pages.add(page.build());
	}

	@Override
	public void openConversation(Player player, Conversation conversation) {
		plugin.markRead(player, conversation);
		Messages m = plugin.messages();
		MessageFormat format = plugin.format();
		String name = conversation.otherName();
		boolean online = plugin.isOnline(conversation);
		boolean blocked = plugin.store().isBlocked(player.getUniqueId(), conversation.otherId());

		TextComponent.Builder header = Component.text()
			.append(Component.text(name, NamedTextColor.BLACK, TextDecoration.BOLD))
			.append(Component.newline())
			.append(m.get(player, online ? "conversation.status.online" : "conversation.status.offline"))
			.append(Component.newline());
		int headerLines = 6;
		if (blocked) {
			header.append(m.get(player, "book.you-blocked")).append(Component.newline());
			headerLines += 2;
		} else if (!online) {
			boolean mail = plugin.getConfig().getBoolean("offline-messages.enabled", true);
			header.append(m.get(player, mail ? "book.offline-mail" : "book.blocked-offline")).append(Component.newline());
			headerLines += 2;
		}
		if (!blocked) {
			header.append(m.get(player, "book.reply")
					.clickEvent(ClickEvent.suggestCommand("/" + plugin.getConfig().getString("send-command", "tell") + " " + name + " "))
					.hoverEvent(HoverEvent.showText(m.get(player, "book.reply-hover", Messages.text("player", name)))))
				.append(Component.text(" "));
		}
		header.append(m.get(player, "book.refresh").clickEvent(ClickEvent.runCommand("/bettertell " + name)))
			.append(Component.newline())
			.append(m.get(player, conversation.pinned() ? "book.unpin" : "book.pin").clickEvent(ClickEvent.runCommand("/bettertell pin " + name)))
			.append(Component.text(" "))
			.append(m.get(player, conversation.muted() ? "book.unmute" : "book.mute").clickEvent(ClickEvent.runCommand("/bettertell mute " + name)))
			.append(Component.newline())
			.append(m.get(player, blocked ? "book.unblock" : "book.block").clickEvent(ClickEvent.runCommand("/bettertell " + (blocked ? "unblock " : "block ") + name)))
			.append(Component.text(" "))
			.append(m.get(player, "book.back").clickEvent(ClickEvent.runCommand("/bettertell")))
			.append(Component.newline());

		List<Conversation.Message> messages = conversation.messages();
		List<Component> pages = new ArrayList<>();
		if (messages.isEmpty()) {
			pages.add(Component.text().append(header.build()).append(Component.newline())
				.append(m.get(player, "conversation.empty", Messages.text("player", name)).colorIfAbsent(NamedTextColor.DARK_GRAY))
				.build());
		} else {
			// Fill pages from the newest message backwards; page one also carries the header.
			List<List<Component>> chunks = new ArrayList<>();
			List<Component> current = new ArrayList<>();
			int room = PAGE_LINES - headerLines;
			for (int i = messages.size() - 1; i >= 0; i--) {
				Conversation.Message message = messages.get(i);
				List<Component> block = new ArrayList<>();
				if (MessageFormat.newDay(messages, i)) {
					block.add(format.day(player, message.timestamp(), true));
				}
				block.add(m.get(player, MessageFormat.lineKey(message, true), format.line(player, conversation, message, true)));
				int lines = 0;
				for (Component line : block) {
					lines += lines(line);
				}
				if (lines > room && !current.isEmpty()) {
					chunks.add(current);
					current = new ArrayList<>();
					room = PAGE_LINES;
				}
				current.addAll(0, block);
				room -= lines;
			}
			chunks.add(current);
			for (int p = 0; p < chunks.size(); p++) {
				TextComponent.Builder page = Component.text();
				if (p == 0) {
					page.append(header.build());
				}
				for (Component line : chunks.get(p)) {
					page.append(line).append(Component.newline());
				}
				pages.add(page.build());
			}
		}
		player.openBook(Book.book(m.get(player, "conversation.title", Messages.text("player", name)), Component.text("BetterTell"), pages));
	}

	@Override
	public void openSearch(Player player, String query) {
		Messages m = plugin.messages();
		MessageFormat format = plugin.format();
		List<ConversationStore.Hit> hits = query.isBlank() ? List.of() : plugin.store().search(player.getUniqueId(), query, SEARCH_RESULTS);
		List<Component> pages = new ArrayList<>();
		TextComponent.Builder page = Component.text()
			.append(m.get(player, hits.isEmpty() ? "search.none" : "search.count",
				Messages.text("query", query), Messages.text("count", String.valueOf(hits.size()))).colorIfAbsent(NamedTextColor.BLACK))
			.append(Component.newline());
		int room = PAGE_LINES - 3;
		for (ConversationStore.Hit hit : hits) {
			Component line = m.get(player, hit.message().outgoing() ? "book.search.line.outgoing" : "book.search.line.incoming",
					format.line(player, hit.conversation(), hit.message(), true))
				.clickEvent(ClickEvent.runCommand("/bettertell " + hit.conversation().otherName()));
			int lines = lines(line);
			if (lines > room) {
				pages.add(page.build());
				page = Component.text();
				room = PAGE_LINES;
			}
			page.append(Component.newline()).append(line);
			room -= lines;
		}
		page.append(Component.newline()).append(Component.newline())
			.append(m.get(player, "book.back").clickEvent(ClickEvent.runCommand("/bettertell")));
		pages.add(page.build());
		player.openBook(Book.book(Component.text(m.raw(player, "search.title")), Component.text("BetterTell"), pages));
	}

	@Override
	public void openBlocked(Player player) {
		Messages m = plugin.messages();
		List<Component> rows = new ArrayList<>();
		for (UUID id : plugin.store().blocked(player.getUniqueId())) {
			String name = nameOf(player, id);
			rows.add(Component.text("⊘ ", NamedTextColor.DARK_RED)
				.append(Component.text(name, NamedTextColor.BLACK))
				.append(Component.text(" "))
				.append(m.get(player, "book.unblock"))
				.clickEvent(ClickEvent.runCommand("/bettertell unblock " + name)));
		}
		List<Component> pages = new ArrayList<>();
		Component footer = Component.text()
			.append(rows.isEmpty() ? m.get(player, "blocked.none").colorIfAbsent(NamedTextColor.DARK_GRAY) : Component.empty())
			.append(Component.newline())
			.append(m.get(player, "book.back").clickEvent(ClickEvent.runCommand("/bettertell")))
			.build();
		addRowPages(pages, m.get(player, "book.blocked-header"), rows, footer);
		player.openBook(Book.book(Component.text(m.raw(player, "blocked.title")), Component.text("BetterTell"), pages));
	}

	private String nameOf(Player player, UUID id) {
		for (Conversation conversation : plugin.store().list(player.getUniqueId())) {
			if (conversation.otherId().equals(id)) {
				return conversation.otherName();
			}
		}
		OfflinePlayer offline = Bukkit.getOfflinePlayer(id);
		return offline.getName() != null ? offline.getName() : id.toString().substring(0, 8);
	}

	/** Roughly how many book lines a component takes. */
	private static int lines(Component component) {
		String plain = PlainTextComponentSerializer.plainText().serialize(component);
		return Math.max(1, (int) Math.ceil(plain.length() / (double) LINE_CHARS));
	}
}
