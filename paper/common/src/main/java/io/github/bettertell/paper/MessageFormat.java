package io.github.bettertell.paper;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

/** Shared pieces of the windows: message text with links and copy-on-click, days, colours. */
public final class MessageFormat {
	private static final Pattern URL = Pattern.compile("(?i)\\b(?:https?://|www\\.)[^\\s<>\"]+[^\\s<>\".,;:!?)\\]]");
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final BetterTellPlugin plugin;

	MessageFormat(BetterTellPlugin plugin) {
		this.plugin = plugin;
	}

	/** The text of a message: click to copy it, and links open in the browser (the game asks first). */
	public Component text(Player viewer, String text, TextColor color) {
		Component base = Component.text(text, color)
			.clickEvent(ClickEvent.copyToClipboard(text))
			.hoverEvent(HoverEvent.showText(plugin.messages().get(viewer, "message.copy-hover")));
		return base.replaceText(TextReplacementConfig.builder()
			.match(URL)
			.replacement(match -> {
				String url = match.content();
				String target = url.toLowerCase().startsWith("www.") ? "https://" + url : url;
				return Component.text(url, NamedTextColor.AQUA, TextDecoration.UNDERLINED)
					.clickEvent(ClickEvent.openUrl(target))
					.hoverEvent(HoverEvent.showText(plugin.messages().get(viewer, "message.link-hover")));
			})
			.build());
	}

	/** The placeholders for one line of a conversation (line.incoming, line.outgoing...). */
	public TagResolver[] line(Player viewer, Conversation conversation, Conversation.Message message, boolean book) {
		TextColor textColor = book ? NamedTextColor.BLACK : NamedTextColor.WHITE;
		if (message.failed() || message.queued()) {
			textColor = book ? NamedTextColor.DARK_GRAY : NamedTextColor.GRAY;
		}
		return new TagResolver[]{
			Messages.text("time", time(message.timestamp())),
			Messages.text("player", conversation.otherName()),
			Placeholder.component("message", text(viewer, message.text(), textColor)),
			Placeholder.styling("you", ownColor(viewer, book))};
	}

	/** The lang key for a line, by who sent it and what happened to it. */
	public static String lineKey(Conversation.Message message, boolean book) {
		String key = !message.outgoing() ? "line.incoming"
			: message.failed() ? "line.outgoing-failed"
			: message.queued() ? "line.outgoing-queued"
			: "line.outgoing";
		return book ? "book." + key : key;
	}

	/** The colour the player picked for their own messages; darker in books, which have a light page. */
	public TextColor ownColor(Player player, boolean book) {
		NamedTextColor color = NamedTextColor.NAMES.valueOr(plugin.settings().color(player), NamedTextColor.GREEN);
		if (!book) {
			return color;
		}
		if (color == NamedTextColor.GREEN) return NamedTextColor.DARK_GREEN;
		if (color == NamedTextColor.AQUA) return NamedTextColor.DARK_AQUA;
		if (color == NamedTextColor.BLUE) return NamedTextColor.DARK_BLUE;
		if (color == NamedTextColor.LIGHT_PURPLE) return NamedTextColor.DARK_PURPLE;
		if (color == NamedTextColor.RED) return NamedTextColor.DARK_RED;
		return NamedTextColor.GOLD;
	}

	/** "Today", "Yesterday" or the date, for a separator line. */
	public Component day(Player viewer, long timestamp, boolean book) {
		LocalDate date = date(timestamp);
		LocalDate today = LocalDate.now();
		String label = date.equals(today) ? plugin.messages().raw(viewer, "day.today")
			: date.equals(today.minusDays(1)) ? plugin.messages().raw(viewer, "day.yesterday")
			: DATE.format(date);
		return plugin.messages().get(viewer, book ? "book.day" : "day.separator", Messages.text("day", label));
	}

	public static boolean newDay(List<Conversation.Message> messages, int index) {
		return index == 0 || !date(messages.get(index - 1).timestamp()).equals(date(messages.get(index).timestamp()));
	}

	public static String time(long timestamp) {
		return TIME.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()));
	}

	private static LocalDate date(long timestamp) {
		return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate();
	}
}
