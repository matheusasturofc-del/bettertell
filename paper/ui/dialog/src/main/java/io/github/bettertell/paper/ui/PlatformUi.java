package io.github.bettertell.paper.ui;

import io.github.bettertell.paper.BetterTellPlugin;
import io.github.bettertell.paper.Conversation;
import io.github.bettertell.paper.Messages;
import io.github.bettertell.paper.PlayerSettings;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** The window as native Minecraft dialogs (1.21.6 and newer): nothing to install on the client. */
public final class PlatformUi implements MessageUi {
	public static final String KIND = "dialogs";

	private static final int MAX_CONVERSATION_BUTTONS = 20;
	private static final int SHOWN_MESSAGES = 12;
	private static final int PEOPLE_PER_PAGE = 8;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm");
	private static final ClickCallback.Options CALLBACK_OPTIONS = ClickCallback.Options.builder()
		.uses(1)
		.lifetime(Duration.ofMinutes(30))
		.build();

	private final BetterTellPlugin plugin;

	public PlatformUi(BetterTellPlugin plugin) {
		this.plugin = plugin;
	}

	@Override
	public void openList(Player player) {
		openList(player, 0);
	}

	/** @param peoplePage page of the "players on the server" row */
	private void openList(Player player, int peoplePage) {
		Messages m = plugin.messages();
		List<Conversation> conversations = plugin.store().list(player.getUniqueId());
		List<Conversation> shown = conversations.subList(0, Math.min(MAX_CONVERSATION_BUTTONS, conversations.size()));

		// Players on the server that are not in the list yet, a page at a time
		List<Player> people = new ArrayList<>();
		for (Player online : MessageUi.onlinePlayers(player)) {
			if (shown.stream().noneMatch(c -> c.otherId().equals(online.getUniqueId()))) {
				people.add(online);
			}
		}
		int pages = Math.max(1, (people.size() + PEOPLE_PER_PAGE - 1) / PEOPLE_PER_PAGE);
		int page = Math.clamp(peoplePage, 0, pages - 1);

		List<ActionButton> buttons = new ArrayList<>();
		for (Conversation conversation : shown) {
			boolean online = Bukkit.getPlayer(conversation.otherId()) != null;
			Component label = conversation.unread() > 0
				? m.get(player, "list.unread", Messages.text("player", conversation.otherName()), Messages.text("count", String.valueOf(conversation.unread())))
				: Component.text(conversation.otherName());
			buttons.add(ActionButton.builder(label)
				.tooltip(m.get(player, online ? "list.online-tooltip" : "list.offline-tooltip"))
				.width(150)
				.action(callback((response, p) -> plugin.ui().openConversation(p, conversation)))
				.build());
		}
		for (Player person : people.subList(page * PEOPLE_PER_PAGE, Math.min(people.size(), (page + 1) * PEOPLE_PER_PAGE))) {
			String personName = person.getName();
			buttons.add(ActionButton.builder(m.get(player, "list.person", Messages.text("player", personName)))
				.tooltip(m.get(player, "list.person-tooltip", Messages.text("player", personName)))
				.width(150)
				.action(callback((response, p) -> {
					if (!plugin.openConversation(p, personName)) {
						p.sendMessage(plugin.messages().get(p, "error.offline", Messages.text("player", personName)));
						openList(p, page);
					}
				}))
				.build());
		}
		if (pages > 1) {
			buttons.add(ActionButton.builder(Component.text(m.raw(player, "list.previous")))
				.width(150)
				.action(callback((response, p) -> openList(p, page == 0 ? pages - 1 : page - 1)))
				.build());
			buttons.add(ActionButton.builder(Component.text(m.raw(player, "list.next")))
				.width(150)
				.action(callback((response, p) -> openList(p, (page + 1) % pages)))
				.build());
		}
		buttons.add(ActionButton.builder(Component.text(m.raw(player, "list.open")))
			.tooltip(Component.text(m.raw(player, "list.open-tooltip")))
			.width(150)
			.action(callback((response, p) -> {
				String name = response.getText("new");
				if (name == null || name.isBlank() || !plugin.openConversation(p, name.strip())) {
					if (name != null && !name.isBlank()) {
						p.sendMessage(plugin.messages().get(p, "error.offline", Messages.text("player", name.strip())));
					}
					openList(p, page);
				}
			}))
			.build());
		buttons.add(ActionButton.builder(m.get(player, "button.language", Messages.component("language", m.languageName(player))))
			.width(150)
			.action(callback((response, p) -> {
				PlayerSettings settings = plugin.settings();
				String current = settings.language(p) == null ? "auto" : settings.language(p);
				int next = (PlayerSettings.LANGUAGES.indexOf(current) + 1) % PlayerSettings.LANGUAGES.size();
				settings.setLanguage(p, PlayerSettings.LANGUAGES.get(next));
				openList(p, page);
			}))
			.build());
		boolean alerts = plugin.settings().alerts(player);
		buttons.add(ActionButton.builder(m.get(player, "button.alerts", Messages.text("state", alerts ? "✔" : "✘")))
			.width(150)
			.action(callback((response, p) -> {
				plugin.settings().setAlerts(p, !plugin.settings().alerts(p));
				openList(p, page);
			}))
			.build());

		List<DialogBody> body = new ArrayList<>();
		body.add(DialogBody.plainMessage(m.get(player, conversations.isEmpty() ? "list.empty" : "list.intro"), 300));
		body.add(DialogBody.plainMessage(people.isEmpty()
			? m.get(player, "list.people-none")
			: m.get(player, pages > 1 ? "list.people-pages" : "list.people",
				Messages.text("count", String.valueOf(people.size())),
				Messages.text("page", String.valueOf(page + 1)),
				Messages.text("pages", String.valueOf(pages))), 300));
		List<DialogInput> inputs = List.of(DialogInput.text("new", Component.text(m.raw(player, "list.new-label")))
			.width(300)
			.maxLength(17)
			.build());

		DialogBase base = DialogBase.builder(Component.text(m.raw(player, "title")))
			.canCloseWithEscape(true)
			.pause(false)
			.afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
			.body(body)
			.inputs(inputs)
			.build();
		ActionButton close = ActionButton.builder(Component.text(m.raw(player, "list.close"))).width(150).build();
		show(player, base, DialogType.multiAction(buttons).columns(2).exitAction(close).build());
	}

	@Override
	public void openConversation(Player player, Conversation conversation) {
		conversation.markRead();
		Messages m = plugin.messages();
		String name = conversation.otherName();
		boolean online = Bukkit.getPlayer(conversation.otherId()) != null;

		List<DialogBody> body = new ArrayList<>();
		body.add(DialogBody.plainMessage(m.get(player, online ? "conversation.status.online" : "conversation.status.offline"), 300));
		if (!online) {
			body.add(DialogBody.plainMessage(m.get(player, "conversation.blocked-offline", Messages.text("player", name)), 300));
		}
		List<Conversation.Message> messages = conversation.messages();
		if (messages.isEmpty()) {
			body.add(DialogBody.plainMessage(m.get(player, "conversation.empty", Messages.text("player", name)), 300));
		} else {
			int from = Math.max(0, messages.size() - SHOWN_MESSAGES);
			if (from > 0) {
				body.add(DialogBody.plainMessage(m.get(player, "conversation.older", Messages.text("count", String.valueOf(from))), 300));
			}
			for (Conversation.Message message : messages.subList(from, messages.size())) {
				String key = message.failed() ? "line.outgoing-failed" : message.outgoing() ? "line.outgoing" : "line.incoming";
				body.add(DialogBody.plainMessage(m.get(player, key,
					Messages.text("time", time(message.timestamp())),
					Messages.text("player", name),
					Messages.text("message", message.text())), 300));
			}
		}

		List<DialogInput> inputs = List.of(DialogInput.text("message", Component.text(m.raw(player, "conversation.message-label")))
			.width(300)
			.maxLength(240)
			.build());

		List<ActionButton> buttons = List.of(
			ActionButton.builder(Component.text(m.raw(player, "conversation.send")))
				.width(100)
				.action(callback((response, p) -> {
					String text = response.getText("message");
					if (text != null && !text.isBlank()) {
						plugin.whispers().send(p, name, text);
					}
					plugin.openConversation(p, name);
				}))
				.build(),
			ActionButton.builder(Component.text(m.raw(player, "conversation.refresh")))
				.width(100)
				.action(callback((response, p) -> plugin.openConversation(p, name)))
				.build());
		ActionButton back = ActionButton.builder(Component.text(m.raw(player, "conversation.back")))
			.width(100)
			.action(callback((response, p) -> openList(p)))
			.build();

		DialogBase base = DialogBase.builder(m.get(player, "conversation.title", Messages.text("player", name)))
			.canCloseWithEscape(true)
			.pause(false)
			.afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
			.body(body)
			.inputs(inputs)
			.build();
		show(player, base, DialogType.multiAction(buttons).columns(2).exitAction(back).build());
	}

	private void show(Player player, DialogBase base, DialogType type) {
		Dialog dialog = Dialog.create(factory -> factory.empty().base(base).type(type));
		player.showDialog(dialog);
	}

	/** A button action that runs on the main thread, for the player who clicked. */
	private DialogAction callback(BiConsumer<DialogResponseView, Player> action) {
		return DialogAction.customClick((response, audience) -> {
			if (audience instanceof Player player) {
				Bukkit.getScheduler().runTask(plugin, () -> {
					if (player.isOnline()) {
						action.accept(response, player);
					}
				});
			}
		}, CALLBACK_OPTIONS);
	}

	private static String time(long timestamp) {
		var zoned = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault());
		return zoned.toLocalDate().equals(LocalDate.now()) ? TIME.format(zoned) : DATE_TIME.format(zoned);
	}
}
