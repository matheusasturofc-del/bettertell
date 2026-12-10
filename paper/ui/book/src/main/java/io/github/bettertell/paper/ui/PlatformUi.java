package io.github.bettertell.paper.ui;

import io.github.bettertell.paper.BetterTellPlugin;
import io.github.bettertell.paper.Conversation;
import io.github.bettertell.paper.Messages;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * The window as a written book, for versions without dialogs (before 1.21.6). Page one holds the
 * buttons and the newest messages; older messages follow on the next pages.
 */
public final class PlatformUi implements MessageUi {
	public static final String KIND = "book";

	/** A book page shows about 14 lines of about 19 characters. */
	private static final int PAGE_LINES = 14;
	private static final int LINE_CHARS = 19;
	private static final int CONVERSATIONS_PER_PAGE = 11;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm");

	private final BetterTellPlugin plugin;

	public PlatformUi(BetterTellPlugin plugin) {
		this.plugin = plugin;
	}

	@Override
	public void openList(Player player) {
		Messages m = plugin.messages();
		List<Conversation> conversations = plugin.store().list(player.getUniqueId());
		List<Component> pages = new ArrayList<>();

		TextComponent.Builder page = Component.text().append(m.get(player, "book.list-header")).append(Component.newline());
		int onPage = 0;
		for (Conversation conversation : conversations) {
			if (onPage == CONVERSATIONS_PER_PAGE) {
				pages.add(page.build());
				page = Component.text();
				onPage = 0;
			}
			boolean online = Bukkit.getPlayer(conversation.otherId()) != null;
			Component line = Component.text("▶ ", online ? NamedTextColor.DARK_GREEN : NamedTextColor.DARK_GRAY)
				.append(Component.text(conversation.otherName(), NamedTextColor.BLACK));
			if (conversation.unread() > 0) {
				line = line.append(Component.text(" (" + conversation.unread() + ")", NamedTextColor.DARK_RED));
			}
			page.append(Component.newline()).append(line
				.clickEvent(ClickEvent.runCommand("/bettertell " + conversation.otherName()))
				.hoverEvent(HoverEvent.showText(m.get(player, online ? "list.online-tooltip" : "list.offline-tooltip"))));
			onPage++;
		}
		page.append(Component.newline()).append(Component.newline())
			.append(m.get(player, conversations.isEmpty() ? "list.empty" : "book.new-hint").colorIfAbsent(NamedTextColor.DARK_GRAY));
		pages.add(page.build());

		// Players on the server that have no conversation yet: click one to start
		List<Player> people = new ArrayList<>();
		for (Player online : MessageUi.onlinePlayers(player)) {
			if (conversations.stream().noneMatch(c -> c.otherId().equals(online.getUniqueId()))) {
				people.add(online);
			}
		}
		page = Component.text().append(m.get(player, "book.people-header"));
		if (people.isEmpty()) {
			page.append(Component.newline()).append(Component.newline())
				.append(m.get(player, "list.people-none").colorIfAbsent(NamedTextColor.DARK_GRAY));
		}
		onPage = 0;
		for (Player person : people) {
			if (onPage == CONVERSATIONS_PER_PAGE) {
				pages.add(page.build());
				page = Component.text().append(m.get(player, "book.people-header"));
				onPage = 0;
			}
			page.append(Component.newline()).append(Component.text("+ ", NamedTextColor.DARK_GREEN)
				.append(Component.text(person.getName(), NamedTextColor.BLACK))
				.clickEvent(ClickEvent.runCommand("/bettertell " + person.getName()))
				.hoverEvent(HoverEvent.showText(m.get(player, "list.person-tooltip", Messages.text("player", person.getName())))));
			onPage++;
		}
		pages.add(page.build());

		player.openBook(Book.book(Component.text(m.raw(player, "title")), Component.text("BetterTell"), pages));
	}

	@Override
	public void openConversation(Player player, Conversation conversation) {
		conversation.markRead();
		Messages m = plugin.messages();
		String name = conversation.otherName();
		boolean online = Bukkit.getPlayer(conversation.otherId()) != null;

		Component header = Component.text()
			.append(Component.text(name, NamedTextColor.BLACK, TextDecoration.BOLD))
			.append(Component.newline())
			.append(m.get(player, online ? "conversation.status.online" : "conversation.status.offline"))
			.append(Component.newline())
			.append(online ? Component.empty() : m.get(player, "book.blocked-offline").append(Component.newline()))
			.append(m.get(player, "book.reply")
				.clickEvent(ClickEvent.suggestCommand("/" + plugin.getConfig().getString("send-command", "tell") + " " + name + " "))
				.hoverEvent(HoverEvent.showText(m.get(player, "book.reply-hover", Messages.text("player", name)))))
			.append(Component.text(" "))
			.append(m.get(player, "book.refresh").clickEvent(ClickEvent.runCommand("/bettertell " + name)))
			.append(Component.newline())
			.append(m.get(player, "book.back").clickEvent(ClickEvent.runCommand("/bettertell")))
			.append(Component.newline())
			.build();
		int headerLines = online ? 5 : 7;

		List<Conversation.Message> messages = conversation.messages();
		List<Component> pages = new ArrayList<>();
		if (messages.isEmpty()) {
			pages.add(Component.text().append(header).append(Component.newline())
				.append(m.get(player, "conversation.empty", Messages.text("player", name)).colorIfAbsent(NamedTextColor.DARK_GRAY))
				.build());
		} else {
			// Fill pages from the newest message backwards; page one also carries the header.
			List<List<Component>> chunks = new ArrayList<>();
			List<Component> current = new ArrayList<>();
			int room = PAGE_LINES - headerLines;
			for (int i = messages.size() - 1; i >= 0; i--) {
				Conversation.Message message = messages.get(i);
				String key = message.failed() ? "book.line.outgoing-failed" : message.outgoing() ? "book.line.outgoing" : "book.line.incoming";
				Component line = m.get(player, key,
					Messages.text("time", time(message.timestamp())),
					Messages.text("player", name),
					Messages.text("message", message.text()));
				int lines = Math.max(1, (int) Math.ceil(PlainLength.of(line) / (double) LINE_CHARS));
				if (lines > room && !current.isEmpty()) {
					chunks.add(current);
					current = new ArrayList<>();
					room = PAGE_LINES;
				}
				current.add(0, line);
				room -= lines;
			}
			chunks.add(current);
			for (int p = 0; p < chunks.size(); p++) {
				TextComponent.Builder page = Component.text();
				if (p == 0) {
					page.append(header);
				}
				for (Component line : chunks.get(p)) {
					page.append(line).append(Component.newline());
				}
				pages.add(page.build());
			}
		}
		player.openBook(Book.book(m.get(player, "conversation.title", Messages.text("player", name)), Component.text("BetterTell"), pages));
	}

	private static String time(long timestamp) {
		var zoned = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault());
		return zoned.toLocalDate().equals(LocalDate.now()) ? TIME.format(zoned) : DATE_TIME.format(zoned);
	}

	/** Length of a component's visible text. */
	private static final class PlainLength {
		static int of(Component component) {
			return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(component).length();
		}
	}
}
