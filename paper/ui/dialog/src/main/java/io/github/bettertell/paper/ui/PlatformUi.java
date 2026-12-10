package io.github.bettertell.paper.ui;

import io.github.bettertell.paper.BetterTellPlugin;
import io.github.bettertell.paper.Conversation;
import io.github.bettertell.paper.ConversationStore;
import io.github.bettertell.paper.MessageFormat;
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
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/** The window as native Minecraft dialogs (1.21.6 and newer): nothing to install on the client. */
public final class PlatformUi implements MessageUi {
	public static final String KIND = "dialogs";

	private static final int MAX_CONVERSATION_BUTTONS = 20;
	private static final int SHOWN_MESSAGES = 12;
	private static final int PEOPLE_PER_PAGE = 8;
	private static final int SEARCH_RESULTS = 20;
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
		ConversationStore store = plugin.store();
		List<Conversation> conversations = store.list(player.getUniqueId());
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
			boolean online = plugin.isOnline(conversation);
			buttons.add(ActionButton.builder(conversationLabel(player, conversation))
				.tooltip(m.get(player, online ? "list.online-tooltip" : "list.offline-tooltip"))
				.width(150)
				.action(callback((response, p) -> openConversation(p, conversation)))
				.build());
		}
		for (Player person : people.subList(page * PEOPLE_PER_PAGE, Math.min(people.size(), (page + 1) * PEOPLE_PER_PAGE))) {
			String personName = person.getName();
			buttons.add(ActionButton.builder(m.get(player, "list.person", Messages.text("player", personName)))
				.tooltip(m.get(player, "list.person-tooltip", Messages.text("player", personName)))
				.width(150)
				.action(callback((response, p) -> {
					if (!plugin.openConversation(p, personName)) {
						p.sendMessage(plugin.messages().get(p, "error.unknown-offline", Messages.text("player", personName)));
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
						p.sendMessage(plugin.messages().get(p, "error.unknown-offline", Messages.text("player", name.strip())));
					}
					openList(p, page);
				}
			}))
			.build());
		buttons.add(ActionButton.builder(Component.text(m.raw(player, "list.search")))
			.tooltip(Component.text(m.raw(player, "list.search-tooltip")))
			.width(150)
			.action(callback((response, p) -> {
				String query = response.getText("search");
				if (query == null || query.isBlank()) {
					openList(p, page);
				} else {
					openSearch(p, query.strip());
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
		buttons.add(ActionButton.builder(m.get(player, "button.color",
				Messages.component("color", m.colorName(player, plugin.settings().color(player)))))
			.tooltip(m.get(player, "button.color-tooltip"))
			.width(150)
			.action(callback((response, p) -> {
				plugin.settings().setColor(p, plugin.settings().nextColor(p));
				openList(p, page);
			}))
			.build());
		int blockedCount = store.blocked(player.getUniqueId()).size();
		buttons.add(ActionButton.builder(m.get(player, "button.blocked", Messages.text("count", String.valueOf(blockedCount))))
			.width(150)
			.action(callback((response, p) -> openBlocked(p)))
			.build());

		List<DialogBody> body = new ArrayList<>();
		body.add(DialogBody.plainMessage(m.get(player, conversations.isEmpty() ? "list.empty" : "list.intro"), 300));
		// Everyone online may already have a button above: then there is nothing to say here.
		if (!people.isEmpty() || MessageUi.onlinePlayers(player).isEmpty()) {
			body.add(DialogBody.plainMessage(people.isEmpty()
				? m.get(player, "list.people-none")
				: m.get(player, pages > 1 ? "list.people-pages" : "list.people",
					Messages.text("count", String.valueOf(people.size())),
					Messages.text("page", String.valueOf(page + 1)),
					Messages.text("pages", String.valueOf(pages))), 300));
		}
		List<DialogInput> inputs = List.of(
			DialogInput.text("new", Component.text(m.raw(player, "list.new-label"))).width(300).maxLength(17).build(),
			DialogInput.text("search", Component.text(m.raw(player, "list.search-label"))).width(300).maxLength(40).build());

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

	/** Name, unread count and the little marks: pinned, muted, blocked. */
	private Component conversationLabel(Player player, Conversation conversation) {
		Messages m = plugin.messages();
		Component label = Component.empty();
		if (conversation.pinned()) {
			label = label.append(m.get(player, "mark.pinned"));
		}
		label = label.append(Component.text(conversation.otherName()));
		if (conversation.unread() > 0) {
			label = label.append(m.get(player, "list.unread-count", Messages.text("count", String.valueOf(conversation.unread()))));
		}
		if (conversation.muted()) {
			label = label.append(m.get(player, "mark.muted"));
		}
		if (plugin.store().isBlocked(player.getUniqueId(), conversation.otherId())) {
			label = label.append(m.get(player, "mark.blocked"));
		}
		return label;
	}

	@Override
	public void openConversation(Player player, Conversation conversation) {
		plugin.markRead(player, conversation);
		Messages m = plugin.messages();
		MessageFormat format = plugin.format();
		String name = conversation.otherName();
		boolean online = plugin.isOnline(conversation);
		boolean blocked = plugin.store().isBlocked(player.getUniqueId(), conversation.otherId());

		List<DialogBody> body = new ArrayList<>();
		body.add(DialogBody.plainMessage(m.get(player, online ? "conversation.status.online" : "conversation.status.offline"), 300));
		if (blocked) {
			body.add(DialogBody.plainMessage(m.get(player, "conversation.you-blocked", Messages.text("player", name)), 300));
		} else if (!online) {
			boolean mail = plugin.getConfig().getBoolean("offline-messages.enabled", true);
			body.add(DialogBody.plainMessage(m.get(player, mail ? "conversation.offline-mail" : "conversation.blocked-offline",
				Messages.text("player", name)), 300));
		}
		List<Conversation.Message> messages = conversation.messages();
		if (messages.isEmpty()) {
			body.add(DialogBody.plainMessage(m.get(player, "conversation.empty", Messages.text("player", name)), 300));
		} else {
			int from = Math.max(0, messages.size() - SHOWN_MESSAGES);
			if (from > 0) {
				body.add(DialogBody.plainMessage(m.get(player, "conversation.older", Messages.text("count", String.valueOf(from))), 300));
			}
			for (int i = from; i < messages.size(); i++) {
				Conversation.Message message = messages.get(i);
				if (i == from || MessageFormat.newDay(messages, i)) {
					body.add(DialogBody.plainMessage(format.day(player, message.timestamp(), false), 300));
				}
				body.add(DialogBody.plainMessage(m.get(player, MessageFormat.lineKey(message, false),
					format.line(player, conversation, message, false)), 300));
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
					reopen(p, conversation);
				}))
				.build(),
			ActionButton.builder(Component.text(m.raw(player, "conversation.refresh")))
				.width(100)
				.action(callback((response, p) -> reopen(p, conversation)))
				.build(),
			ActionButton.builder(m.get(player, conversation.pinned() ? "conversation.unpin" : "conversation.pin"))
				.width(100)
				.action(callback((response, p) -> {
					plugin.store().setPinned(p.getUniqueId(), conversation, !conversation.pinned());
					reopen(p, conversation);
				}))
				.build(),
			ActionButton.builder(m.get(player, conversation.muted() ? "conversation.unmute" : "conversation.mute"))
				.tooltip(m.get(player, "conversation.mute-tooltip"))
				.width(100)
				.action(callback((response, p) -> {
					plugin.store().setMuted(p.getUniqueId(), conversation, !conversation.muted());
					reopen(p, conversation);
				}))
				.build(),
			ActionButton.builder(m.get(player, blocked ? "conversation.unblock" : "conversation.block"))
				.tooltip(m.get(player, "conversation.block-tooltip", Messages.text("player", name)))
				.width(100)
				.action(callback((response, p) -> {
					boolean now = plugin.store().isBlocked(p.getUniqueId(), conversation.otherId());
					plugin.store().setBlocked(p.getUniqueId(), conversation.otherId(), !now);
					reopen(p, conversation);
				}))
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
		show(player, base, DialogType.multiAction(buttons).columns(3).exitAction(back).build());
	}

	/** Shows a conversation again, picking up new messages (the conversation may have been closed meanwhile). */
	private void reopen(Player player, Conversation conversation) {
		Conversation current = plugin.store().get(player.getUniqueId(), conversation.otherId(), conversation.otherName());
		openConversation(player, current);
	}

	@Override
	public void openSearch(Player player, String query) {
		Messages m = plugin.messages();
		MessageFormat format = plugin.format();
		List<ConversationStore.Hit> hits = plugin.store().search(player.getUniqueId(), query, SEARCH_RESULTS);

		List<DialogBody> body = new ArrayList<>();
		body.add(DialogBody.plainMessage(m.get(player, hits.isEmpty() ? "search.none" : "search.count",
			Messages.text("query", query), Messages.text("count", String.valueOf(hits.size()))), 300));
		Map<UUID, Conversation> found = new LinkedHashMap<>();
		for (ConversationStore.Hit hit : hits) {
			found.putIfAbsent(hit.conversation().otherId(), hit.conversation());
			body.add(DialogBody.plainMessage(m.get(player, hit.message().outgoing() ? "search.line.outgoing" : "search.line.incoming",
				format.line(player, hit.conversation(), hit.message(), false)), 300));
		}

		List<ActionButton> buttons = new ArrayList<>();
		for (Conversation conversation : found.values()) {
			if (buttons.size() == 8) {
				break;
			}
			buttons.add(ActionButton.builder(m.get(player, "search.open", Messages.text("player", conversation.otherName())))
				.width(150)
				.action(callback((response, p) -> reopen(p, conversation)))
				.build());
		}
		buttons.add(ActionButton.builder(Component.text(m.raw(player, "list.search")))
			.width(150)
			.action(callback((response, p) -> {
				String again = response.getText("search");
				if (again == null || again.isBlank()) {
					openList(p);
				} else {
					openSearch(p, again.strip());
				}
			}))
			.build());

		List<DialogInput> inputs = List.of(DialogInput.text("search", Component.text(m.raw(player, "list.search-label")))
			.width(300).maxLength(40).initial(query).build());
		DialogBase base = DialogBase.builder(Component.text(m.raw(player, "search.title")))
			.canCloseWithEscape(true)
			.pause(false)
			.afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
			.body(body)
			.inputs(inputs)
			.build();
		ActionButton back = ActionButton.builder(Component.text(m.raw(player, "conversation.back")))
			.width(150)
			.action(callback((response, p) -> openList(p)))
			.build();
		show(player, base, DialogType.multiAction(buttons).columns(2).exitAction(back).build());
	}

	@Override
	public void openBlocked(Player player) {
		Messages m = plugin.messages();
		List<ActionButton> buttons = new ArrayList<>();
		for (UUID id : plugin.store().blocked(player.getUniqueId())) {
			String name = nameOf(player, id);
			buttons.add(ActionButton.builder(m.get(player, "blocked.unblock", Messages.text("player", name)))
				.width(200)
				.action(callback((response, p) -> {
					plugin.store().setBlocked(p.getUniqueId(), id, false);
					p.sendMessage(plugin.messages().get(p, "command.unblocked", Messages.text("player", name)));
					openBlocked(p);
				}))
				.build());
		}
		List<DialogBody> body = List.of(DialogBody.plainMessage(m.get(player, buttons.isEmpty() ? "blocked.none" : "blocked.intro"), 300));
		DialogBase base = DialogBase.builder(Component.text(m.raw(player, "blocked.title")))
			.canCloseWithEscape(true)
			.pause(false)
			.afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)
			.body(body)
			.build();
		ActionButton back = ActionButton.builder(Component.text(m.raw(player, "conversation.back")))
			.width(150)
			.action(callback((response, p) -> openList(p)))
			.build();
		show(player, base, DialogType.multiAction(buttons).columns(1).exitAction(back).build());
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
}
