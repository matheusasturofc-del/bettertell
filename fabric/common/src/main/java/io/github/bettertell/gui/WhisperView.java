package io.github.bettertell.gui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.bettertell.BetterTellConfig;
import io.github.bettertell.Lang;
import io.github.bettertell.Platform;
import io.github.bettertell.chat.ChatMessage;
import io.github.bettertell.chat.Conversation;
import io.github.bettertell.chat.ConversationManager;
import io.github.bettertell.chat.Search;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The private-message window, shared by every Minecraft version: layout, widgets, drawing and
 * input handling. Each version's WhisperScreen only forwards its Screen callbacks here.
 * Drawn like a classic inventory: bevelled panel, a strip of the players online on top, the
 * searchable conversation list on the left and the selected conversation on the right.
 */
public final class WhisperView {
	// Message log colours (the same in every theme, like the vanilla chat)
	private static final int BUBBLE_IN = 0xFF2C2C2C;
	private static final int BUBBLE_IN_BORDER = 0xFF5A5A5A;
	private static final int BUBBLE_FAILED = 0xFF3B1414;
	private static final int BUBBLE_FAILED_BORDER = 0xFFAA2A2A;
	private static final int MATCH_BORDER = 0xFFFFFF55;
	private static final int FAILED = 0xFFFF5555;
	private static final int BANNER = 0xFF4A0E0E;
	private static final int BANNER_BORDER = 0xFFAA2A2A;
	private static final int BANNER_REASON = 0xFFE8B8B8;
	private static final int BLOCK_BANNER = 0xFF2A2A2A;
	private static final int BLOCK_BANNER_BORDER = 0xFF6F6F6F;
	private static final int NAME_IN = 0xFFFFFF55;
	private static final int TIME = 0xFF808080;
	private static final int DAY_LINE = 0xFF3A3A3A;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int TEXT_PENDING = 0xFFAAAAAA;
	private static final int LINK = 0x55AAFF;
	private static final int PIN = 0xFFFFC94A;
	private static final int MENU = 0xF0101010;
	private static final int MENU_BORDER = 0xFF6F6F6F;
	private static final int MENU_HOVER = 0xFF3A3A3A;

	private static final Pattern VALID_NAME = Pattern.compile("^[.*]?[A-Za-z0-9_]{1,16}$");
	/** Tab-list entries that are real players (servers also list NPCs and decorations there). */
	private static final Pattern PLAYER_NAME = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
	private static final Pattern URL = Pattern.compile("(?i)\\b(?:https?://|www\\.)[^\\s<>\"]+[^\\s<>\".,;:!?)\\]]");
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final long GROUP_GAP_MS = 5 * 60 * 1000;
	private static final long COPIED_MS = 1_500;
	private static final int ROW_HEIGHT = 20;
	private static final int ROW_CLOSE_WIDTH = 11;
	private static final int PAD = 7;
	private static final int TOGGLE_WIDTH = 74;
	private static final int STRIP_HEIGHT = 22;
	private static final int ARROW_WIDTH = 14;
	private static final int CHIP_GAP = 3;
	private static final int DAY_HEIGHT = 14;
	private static final int MENU_ROW = 14;

	private enum MenuItem { PIN, MUTE, BLOCK, CLOSE }

	private static String lastSelected;

	private WidgetHost host;
	private Font font;
	private Theme theme = Theme.current();
	private BubbleColor bubble = BubbleColor.current();

	private String selected;
	private EditBox input;
	private EditBox newName;
	private EditBox search;
	private Button sendButton;
	private Button menuButton;
	private Tooltip menuTooltip;
	private String lastMatchKey = "";
	/** The menu button's tooltip is hidden while the menu is open, or it would cover the first item. */
	private boolean menuTooltipHidden;
	private Button peopleLeft;
	private Button peopleRight;

	private int left, top, panelWidth, panelHeight;
	private int stripX, stripY, stripW;
	private int listX, listY, listW, listH;
	private int rightX, rightW, headerY;
	private int logX, logY, logW, logH;
	private int themeIconX;
	private int themeIconY;
	private int titleMax;

	private double messageScroll;
	private double listScroll;
	private double peopleScroll;
	private int maxMessageScroll;
	private int maxPeopleScroll;
	private int tabIndex = -1;
	private String tabPrefix;

	private boolean menuOpen;
	private long copiedUntil;

	private final Map<ChatMessage, Wrapped> wrapCache = new IdentityHashMap<>();
	/** Where each visible line and bubble was drawn this frame, for clicks on links and right-clicks to copy. */
	private final List<LineHit> lineHits = new ArrayList<>();
	private final List<BubbleHit> bubbleHits = new ArrayList<>();

	private record Wrapped(int width, String text, List<FormattedCharSequence> lines, int maxLineWidth) {
	}

	private record LineHit(int x, int y, FormattedCharSequence line) {
	}

	private record BubbleHit(int x, int y, int w, int h, ChatMessage message) {
	}

	/** @param playerName conversation to open, or null for the last one used */
	public WhisperView(String playerName) {
		if (playerName != null) {
			selected = ConversationManager.get().getOrCreate(playerName).playerName();
		} else if (lastSelected != null && ConversationManager.get().find(lastSelected) != null) {
			selected = lastSelected;
		} else {
			List<Conversation> all = ConversationManager.get().sorted();
			selected = all.isEmpty() ? null : all.get(0).playerName();
		}
	}

	public static Component title() {
		return Lang.tr("bettertell.title");
	}

	/** True when this window has the conversation with that player open. */
	public boolean isShowing(String playerName) {
		return selected != null && selected.equalsIgnoreCase(playerName);
	}

	/** Called from Screen.init(): lays out and adds the widgets. Returns the widget to focus first. */
	public EditBox init(WidgetHost host, int width, int height) {
		this.host = host;
		this.font = host.font();
		this.theme = Theme.current();
		this.bubble = BubbleColor.current();
		String keptInput = input != null ? input.getValue() : "";
		String keptName = newName != null ? newName.getValue() : "";
		String keptSearch = search != null ? search.getValue() : "";
		menuOpen = false;

		panelWidth = Math.min(width - 16, 470);
		panelHeight = Math.min(height - 16, 326);
		left = (width - panelWidth) / 2;
		top = (height - panelHeight) / 2;
		int right = left + panelWidth - PAD;
		int bottom = top + panelHeight - PAD;

		stripX = left + PAD;
		stripY = top + 30;
		stripW = right - stripX;
		int contentY = stripY + STRIP_HEIGHT + 6;

		listW = Math.clamp((long) (panelWidth * 0.3), 90, 130);
		listX = left + PAD;
		listY = contentY + 24;
		listH = bottom - 24 - listY;

		rightX = listX + listW + 6;
		rightW = right - rightX;
		headerY = contentY;
		logX = rightX;
		logY = contentY + 24;
		logW = rightW;
		logH = bottom - 24 - logY;

		// Top bar, right to left: close, alerts, chat, language, theme, bubble colour
		BetterTellConfig config = BetterTellConfig.get();
		int closeX = right - 20;
		int toastX = closeX - 4 - TOGGLE_WIDTH;
		int chatX = toastX - 4 - TOGGLE_WIDTH;
		int languageX = chatX - 4 - 20;
		int themeX = languageX - 4 - 20;
		int bubbleX = themeX - 4 - 20;
		titleMax = bubbleX - 4 - (left + 8);

		Button close = host.add(Button.builder(Component.literal("X"), b -> host.close())
			.bounds(closeX, top + 6, 20, 20).build());
		close.setTooltip(Tooltip.create(Lang.tr("bettertell.button.close")));

		Button toastButton = host.add(Button.builder(toggleLabel("bettertell.button.toasts", config.toasts), b -> {
			config.toasts = !config.toasts;
			config.save();
			b.setMessage(toggleLabel("bettertell.button.toasts", config.toasts));
		}).bounds(toastX, top + 6, TOGGLE_WIDTH, 20).build());
		toastButton.setTooltip(Tooltip.create(Lang.tr("bettertell.button.toasts.tooltip")));

		Button chatButton = host.add(Button.builder(toggleLabel("bettertell.button.chat", !config.hideInChat), b -> {
			config.hideInChat = !config.hideInChat;
			config.save();
			b.setMessage(toggleLabel("bettertell.button.chat", !config.hideInChat));
		}).bounds(chatX, top + 6, TOGGLE_WIDTH, 20).build());
		chatButton.setTooltip(Tooltip.create(Lang.tr("bettertell.button.chat.tooltip")));

		host.languageButton(languageX, top + 6,
			Tooltip.create(Lang.tr("bettertell.button.language", Lang.displayName(config.language))), () -> {
				config.language = Lang.next(config.language);
				config.save();
				host.rebuild();
			});

		themeIconX = themeX + 5;
		themeIconY = top + 11;
		Button themeButton = host.add(Button.builder(Component.empty(), b -> {
			config.theme = Theme.next(config.theme);
			config.save();
			host.rebuild();
		}).bounds(themeX, top + 6, 20, 20).build());
		themeButton.setTooltip(Tooltip.create(Lang.tr("bettertell.button.theme", Lang.tr("bettertell.theme." + config.theme))));

		Button bubbleButton = host.add(Button.builder(colored("■", bubble.label()), b -> {
			config.bubbleColor = BubbleColor.next(config.bubbleColor);
			config.save();
			host.rebuild();
		}).bounds(bubbleX, top + 6, 20, 20).build());
		bubbleButton.setTooltip(Tooltip.create(Lang.tr("bettertell.button.bubble", Lang.tr("bettertell.color." + bubble.name()))));

		// Players online
		peopleLeft = host.add(Button.builder(Component.literal("<"), b -> scrollPeople(-1))
			.bounds(stripX, stripY + 1, ARROW_WIDTH, 20).build());
		peopleRight = host.add(Button.builder(Component.literal(">"), b -> scrollPeople(1))
			.bounds(stripX + stripW - ARROW_WIDTH, stripY + 1, ARROW_WIDTH, 20).build());
		peopleLeft.setTooltip(Tooltip.create(Lang.tr("bettertell.people.tooltip")));
		peopleRight.setTooltip(Tooltip.create(Lang.tr("bettertell.people.tooltip")));

		// Search above the conversation list
		search = textField(listX, contentY, listW, Lang.tr("bettertell.search.hint"));
		search.setMaxLength(40);
		search.setValue(keptSearch);
		search.setTooltip(Tooltip.create(Lang.tr("bettertell.search.tooltip")));
		search.setResponder(s -> listScroll = 0);
		host.add(search);

		// Conversation options (pin, mute, block, close)
		menuButton = host.add(Button.builder(Component.literal("⋯"), b -> menuOpen = !menuOpen)
			.bounds(rightX + rightW - 20, headerY, 20, 20).build());
		menuTooltip = Tooltip.create(Lang.tr("bettertell.menu.tooltip"));
		menuButton.setTooltip(menuTooltip);
		menuTooltipHidden = false;

		// Bottom: new conversation and message boxes (drawn by us, the boxes only edit the text)
		newName = textField(listX, bottom - 20, listW - 24, Lang.tr("bettertell.new.hint"));
		newName.setMaxLength(17);
		newName.setValue(keptName);
		newName.setTooltip(Tooltip.create(Lang.tr("bettertell.new.tooltip")));
		newName.setResponder(s -> tabIndex = -1);
		host.add(newName);

		Button plus = host.add(Button.builder(Component.literal("+"), b -> startNewConversation())
			.bounds(listX + listW - 20, bottom - 20, 20, 20).build());
		plus.setTooltip(Tooltip.create(Lang.tr("bettertell.new.tooltip")));

		input = textField(rightX, bottom - 20, rightW - 58, Lang.tr("bettertell.input.narration"));
		input.setValue(keptInput);
		input.setTooltip(Tooltip.create(Lang.tr("bettertell.input.tooltip")));
		host.add(input);

		sendButton = host.add(Button.builder(Lang.tr("bettertell.button.send"), b -> send())
			.bounds(rightX + rightW - 54, bottom - 20, 54, 20).build());

		refreshSelection();
		return selected != null ? input : newName;
	}

	/** A text box without the vanilla frame: the field behind it is drawn in the theme's colours. */
	private EditBox textField(int x, int y, int w, Component narration) {
		// Without its frame a text box draws its text at its top edge, so it sits 6 pixels into the field.
		EditBox box = new EditBox(font, x + 4, y + 6, w - 8, 12, narration);
		box.setBordered(false);
		box.setTextColor(theme.fieldText());
		box.setTextColorUneditable(theme.fieldHint());
		if (theme.isLight()) {
			host.noTextShadow(box);
		}
		box.setHint(hint(narration));
		return box;
	}

	private Component hint(Component text) {
		return text.copy().withStyle(Style.EMPTY.withColor(TextColor.fromRgb(theme.fieldHint() & 0xFFFFFF)));
	}

	private static Component colored(String text, int color) {
		return Component.literal(text).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(color & 0xFFFFFF)));
	}

	private static Component toggleLabel(String key, boolean on) {
		return Lang.tr(key, on ? "✔" : "✘");
	}

	private boolean selectedBlocked() {
		return selected != null && ConversationManager.get().isBlocked(selected);
	}

	private void refreshSelection() {
		boolean has = selected != null;
		boolean canWrite = has && !selectedBlocked();
		input.active = canWrite;
		input.setEditable(canWrite);
		sendButton.active = canWrite;
		menuButton.active = has;
		if (!has) {
			menuOpen = false;
			input.setHint(Component.empty());
		} else if (!canWrite) {
			input.setValue("");
			input.setHint(hint(Lang.tr("bettertell.input.blocked", selected)));
		} else {
			int room = 256 - BetterTellConfig.get().command.length() - selected.length() - 2;
			input.setMaxLength(Math.max(1, room));
			input.setHint(hint(Lang.tr("bettertell.input.hint", selected)));
		}
	}

	private void select(String playerName) {
		selected = playerName;
		lastSelected = playerName;
		messageScroll = 0;
		menuOpen = false;
		Conversation conversation = conversation();
		if (conversation != null) {
			conversation.markRead();
		}
		refreshSelection();
		host.focus(selectedBlocked() ? search : input);
	}

	private Conversation conversation() {
		return selected == null ? null : ConversationManager.get().find(selected);
	}

	private List<Conversation> listed() {
		return ConversationManager.get().search(search == null ? "" : search.getValue());
	}

	private void send() {
		if (selected == null || selectedBlocked()) {
			return;
		}
		String text = input.getValue().strip();
		if (text.isEmpty()) {
			return;
		}
		Platform.get().sendCommand(BetterTellConfig.get().command + " " + selected + " " + text);
		ConversationManager.get().sentFromWindow(selected, text);
		input.setValue("");
		messageScroll = 0;
	}

	private void startNewConversation() {
		String name = newName.getValue().strip();
		if (!VALID_NAME.matcher(name).matches()) {
			return;
		}
		newName.setValue("");
		openWith(name);
	}

	/** Opens the conversation with a player, starting one if needed. */
	private void openWith(String name) {
		String online = Platform.get().onlineName(name);
		if (online != null) {
			name = online;
		}
		ConversationManager.get().getOrCreate(name);
		select(ConversationManager.get().find(name).playerName());
	}

	/** Closes a conversation (the × on its row, or the menu) and forgets its messages. */
	private void closeConversation(Conversation conversation) {
		boolean wasSelected = isShowing(conversation.playerName());
		ConversationManager.get().remove(conversation);
		if (!wasSelected) {
			return;
		}
		List<Conversation> rest = ConversationManager.get().sorted();
		selected = null;
		if (rest.isEmpty()) {
			lastSelected = null;
			refreshSelection();
			host.focus(newName);
		} else {
			select(rest.get(0).playerName());
		}
	}

	private List<MenuItem> menuItems() {
		return List.of(MenuItem.PIN, MenuItem.MUTE, MenuItem.BLOCK, MenuItem.CLOSE);
	}

	private Component menuLabel(MenuItem item, Conversation conversation) {
		return switch (item) {
			case PIN -> Lang.tr(conversation != null && conversation.pinned() ? "bettertell.menu.unpin" : "bettertell.menu.pin");
			case MUTE -> Lang.tr(conversation != null && conversation.muted() ? "bettertell.menu.unmute" : "bettertell.menu.mute");
			case BLOCK -> Lang.tr(selectedBlocked() ? "bettertell.menu.unblock" : "bettertell.menu.block");
			case CLOSE -> Lang.tr("bettertell.menu.close");
		};
	}

	private void runMenu(MenuItem item) {
		menuOpen = false;
		if (selected == null) {
			return;
		}
		Conversation conversation = ConversationManager.get().getOrCreate(selected);
		switch (item) {
			case PIN -> conversation.setPinned(!conversation.pinned());
			case MUTE -> conversation.setMuted(!conversation.muted());
			case BLOCK -> {
				ConversationManager.get().setBlocked(selected, !selectedBlocked());
				refreshSelection();
			}
			case CLOSE -> closeConversation(conversation);
		}
	}

	private int menuWidth(Conversation conversation) {
		int w = 100;
		for (MenuItem item : menuItems()) {
			w = Math.max(w, font.width(menuLabel(item, conversation)) + 12);
		}
		return w;
	}

	/** Tab in the name box cycles through online players that start with what was typed. */
	private void completeName() {
		if (tabIndex < 0) {
			tabPrefix = newName.getValue().toLowerCase(Locale.ROOT);
		}
		List<String> matches = new ArrayList<>();
		for (String name : onlinePlayers()) {
			if (name.toLowerCase(Locale.ROOT).startsWith(tabPrefix)) {
				matches.add(name);
			}
		}
		if (matches.isEmpty()) {
			return;
		}
		int next = (tabIndex + 1) % matches.size();
		newName.setValue(matches.get(next));
		tabIndex = next;
	}

	/** Real players on the server, without you, sorted by name. */
	private List<String> onlinePlayers() {
		String own = Platform.get().ownName();
		List<String> names = new ArrayList<>();
		for (String name : Platform.get().onlinePlayerNames()) {
			if (PLAYER_NAME.matcher(name).matches() && !name.equalsIgnoreCase(own) && !names.contains(name)) {
				names.add(name);
			}
		}
		names.sort(String.CASE_INSENSITIVE_ORDER);
		return names;
	}

	private int chipWidth(String name) {
		return 3 + 16 + 3 + font.width(name) + 5;
	}

	private int chipsX() {
		return stripX + ARROW_WIDTH + 3;
	}

	private int chipsW() {
		return stripW - 2 * (ARROW_WIDTH + 3);
	}

	private void scrollPeople(int direction) {
		peopleScroll = Math.clamp(peopleScroll + direction * chipsW() * 0.75, 0, maxPeopleScroll);
	}

	public void tick() {
		Conversation conversation = conversation();
		if (conversation != null && conversation.unread() > 0) {
			conversation.markRead();
		}
	}

	/** Key presses the window handles itself, before the screen's default handling. */
	public boolean keyPressed(int key) {
		if (key == InputConstants.KEY_ESCAPE && menuOpen) {
			menuOpen = false;
			return true;
		}
		if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
			if (newName.isFocused()) {
				startNewConversation();
				return true;
			}
			if (input.isFocused()) {
				send();
				return true;
			}
			if (search.isFocused()) {
				List<Conversation> found = listed();
				if (!found.isEmpty()) {
					select(found.get(0).playerName());
				}
				return true;
			}
		}
		if (key == InputConstants.KEY_TAB && newName.isFocused()) {
			completeName();
			return true;
		}
		return false;
	}

	/** True when the click lands on the open conversation menu: it must win over the widgets beneath it. */
	public boolean menuContains(double mx, double my) {
		if (!menuOpen) {
			return false;
		}
		int w = menuWidth(conversation());
		int x = rightX + rightW - w;
		int y = headerY + 22;
		return mx >= x && mx < x + w && my >= y && my < y + menuItems().size() * MENU_ROW + 4;
	}

	/** A click about to go to the widgets closes the menu, unless it is on the menu button (which toggles it). */
	public void dismissMenu(double mx, double my) {
		if (menuOpen && !menuContains(mx, my) && !(mx >= menuButton.getX() && mx < menuButton.getX() + 20
			&& my >= menuButton.getY() && my < menuButton.getY() + 20)) {
			menuOpen = false;
		}
	}

	/**
	 * A click. The screen calls this first for clicks on the open menu, otherwise only for clicks no widget
	 * took. Button 0 is the left button, 1 the right one.
	 */
	/** {@code rightClick}: the versions number mouse buttons differently, so each screen says which it was. */
	public boolean mouseClicked(double mx, double my, boolean rightClick) {
		if (menuOpen) {
			if (menuContains(mx, my)) {
				int index = (int) ((my - headerY - 24) / MENU_ROW);
				List<MenuItem> items = menuItems();
				if (index >= 0 && index < items.size()) {
					runMenu(items.get(index));
				}
				return true;
			}
			menuOpen = false;
			if (mx >= menuButton.getX() && mx < menuButton.getX() + 20 && my >= menuButton.getY() && my < menuButton.getY() + 20) {
				return true;
			}
		}
		// Right-click a message to copy it
		if (rightClick) {
			for (BubbleHit hit : bubbleHits) {
				if (mx >= hit.x && mx < hit.x + hit.w && my >= hit.y && my < hit.y + hit.h) {
					Platform.get().copyToClipboard(hit.message.text);
					copiedUntil = System.currentTimeMillis() + COPIED_MS;
					return true;
				}
			}
			return false;
		}
		// A link in a message
		for (LineHit hit : lineHits) {
			if (my >= hit.y && my < hit.y + 9 && mx >= hit.x) {
				String url = linkAt(hit.line, (int) mx - hit.x);
				if (url != null) {
					Platform.get().openLink(url.toLowerCase(Locale.ROOT).startsWith("www.") ? "https://" + url : url);
					return true;
				}
			}
		}
		// A player in the online strip: open (or start) the conversation
		if (my >= stripY + 2 && my < stripY + STRIP_HEIGHT - 1 && mx >= chipsX() && mx < chipsX() + chipsW()) {
			int x = chipsX() + 2 - (int) peopleScroll;
			for (String name : onlinePlayers()) {
				int w = chipWidth(name);
				if (mx >= x && mx < x + w) {
					openWith(name);
					return true;
				}
				x += w + CHIP_GAP;
			}
			return true;
		}
		// The conversation list: × closes a conversation, anywhere else on the row opens it
		if (mx >= listX + 1 && mx < listX + listW - 1 && my >= listY + 1 && my < listY + listH - 1) {
			int index = (int) ((my - listY - 1 + listScroll) / ROW_HEIGHT);
			List<Conversation> all = listed();
			if (index >= 0 && index < all.size()) {
				if (mx >= listX + listW - 1 - ROW_CLOSE_WIDTH) {
					closeConversation(all.get(index));
				} else {
					select(all.get(index).playerName());
				}
				return true;
			}
		}
		// Clicking anywhere on a text field's frame focuses it
		for (EditBox box : List.of(newName, search)) {
			if (inField(box, mx, my)) {
				host.focus(box);
				return true;
			}
		}
		if (selected != null && !selectedBlocked()
			&& (inField(input, mx, my) || mx >= logX && mx < logX + logW && my >= logY && my < logY + logH)) {
			host.focus(input);
			return true;
		}
		return false;
	}

	/** The link under a horizontal position in a drawn line, or null. */
	private String linkAt(FormattedCharSequence line, int x) {
		String[] found = new String[1];
		int[] width = new int[1];
		line.accept((index, style, codePoint) -> {
			int w = font.width(new String(Character.toChars(codePoint)));
			if (x >= width[0] && x < width[0] + w) {
				found[0] = style.getInsertion();
				return false;
			}
			width[0] += w;
			return true;
		});
		return found[0] != null && URL.matcher(found[0]).matches() ? found[0] : null;
	}

	private static boolean inField(EditBox box, double mx, double my) {
		return mx >= box.getX() - 4 && mx < box.getX() + box.getWidth() + 4 && my >= box.getY() - 6 && my < box.getY() + 14;
	}

	public boolean mouseScrolled(double mx, double my, double scrollY) {
		if (menuOpen) {
			return true;
		}
		if (my >= stripY && my < stripY + STRIP_HEIGHT && mx >= stripX && mx < stripX + stripW) {
			peopleScroll = Math.clamp(peopleScroll - scrollY * 30, 0, maxPeopleScroll);
			return true;
		}
		if (mx >= logX && mx < logX + logW && my >= logY && my < logY + logH) {
			messageScroll = Math.clamp(messageScroll + scrollY * 18, 0, maxMessageScroll);
			return true;
		}
		if (mx >= listX && mx < listX + listW && my >= listY && my < listY + listH) {
			int maxList = Math.max(0, listed().size() * ROW_HEIGHT - (listH - 2));
			listScroll = Math.clamp(listScroll - scrollY * ROW_HEIGHT, 0, maxList);
			return true;
		}
		return false;
	}

	// ---------------------------------------------------------------- drawing

	/** Draws everything except the widgets; call before the screen draws its widgets. */
	public void render(Canvas g, int mouseX, int mouseY) {
		if (menuButton != null && menuOpen != menuTooltipHidden) {
			menuTooltipHidden = menuOpen;
			menuButton.setTooltip(menuOpen ? null : menuTooltip);
		}
		drawPanel(g, left, top, panelWidth, panelHeight);

		String titleText = title().getString();
		if (font.width(titleText) > titleMax) {
			titleText = font.plainSubstrByWidth(titleText, Math.max(0, titleMax - font.width("…"))) + "…";
		}
		g.text(titleText, left + 8, top + 12, theme.label(), false);

		drawPeople(g, mouseX, mouseY);
		drawInset(g, listX, listY, listW, listH, theme.slot());
		drawInset(g, logX, logY, logW, logH, theme.log());
		drawField(g, search);
		drawField(g, newName);
		drawField(g, input);

		drawConversationList(g, mouseX, mouseY);
		drawHeader(g);
		drawMessages(g);
	}

	/** Drawn after the widgets, so it covers them: the conversation menu. */
	public void renderOverlay(Canvas g, int mouseX, int mouseY) {
		// The theme button's icon: a small window in the current theme's colours.
		g.fill(themeIconX, themeIconY, themeIconX + 10, themeIconY + 10, 0xFF000000);
		g.fill(themeIconX + 1, themeIconY + 1, themeIconX + 9, themeIconY + 9, theme.panel());
		g.fill(themeIconX + 5, themeIconY + 1, themeIconX + 9, themeIconY + 9, theme.log());
		if (!menuOpen || selected == null) {
			return;
		}
		Conversation conversation = conversation();
		List<MenuItem> items = menuItems();
		int w = menuWidth(conversation);
		int x = rightX + rightW - w;
		int y = headerY + 22;
		int h = items.size() * MENU_ROW + 4;
		g.fill(x, y, x + w, y + h, MENU_BORDER);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, MENU);
		for (int i = 0; i < items.size(); i++) {
			int ry = y + 2 + i * MENU_ROW;
			if (mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + MENU_ROW) {
				g.fill(x + 1, ry, x + w - 1, ry + MENU_ROW, MENU_HOVER);
			}
			MenuItem item = items.get(i);
			int color = item == MenuItem.BLOCK || item == MenuItem.CLOSE ? 0xFFFF7777 : TEXT;
			g.text(menuLabel(item, conversation), x + 6, ry + 3, color, true);
		}
	}

	/** The bevelled container window. */
	private void drawPanel(Canvas g, int x, int y, int w, int h) {
		int light = theme.panelLight();
		int shadow = theme.panelShadow();
		int outline = theme.outline();
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, theme.panel());
		g.fill(x + 2, y + 1, x + w - 3, y + 3, light);
		g.fill(x + 1, y + 2, x + 3, y + h - 3, light);
		g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, shadow);
		g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, shadow);
		g.fill(x + 2, y, x + w - 2, y + 1, outline);
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, outline);
		g.fill(x, y + 2, x + 1, y + h - 2, outline);
		g.fill(x + w - 1, y + 2, x + w, y + h - 2, outline);
		g.fill(x + 1, y + 1, x + 2, y + 2, outline);
		g.fill(x + w - 2, y + 1, x + w - 1, y + 2, outline);
		g.fill(x + 1, y + h - 2, x + 2, y + h - 1, outline);
		g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, outline);
	}

	/** A sunken area, like an inventory slot. */
	private void drawInset(Canvas g, int x, int y, int w, int h, int inner) {
		g.fill(x, y, x + w, y + h, theme.slotShadow());
		g.fill(x + 1, y + 1, x + w, y + h, theme.slotLight());
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, inner);
	}

	/** The frame of a text box: white in the light theme, dark in the others. */
	private void drawField(Canvas g, EditBox box) {
		int x = box.getX() - 4;
		int y = box.getY() - 6;
		int w = box.getWidth() + 8;
		g.fill(x, y, x + w, y + 20, box.isFocused() ? theme.fieldBorderFocused() : theme.fieldBorder());
		g.fill(x + 1, y + 1, x + w - 1, y + 19, theme.field());
	}

	/** The strip of players online: click one to talk to them. */
	private void drawPeople(Canvas g, int mouseX, int mouseY) {
		int x0 = chipsX();
		int w0 = chipsW();
		drawInset(g, x0, stripY, w0, STRIP_HEIGHT, theme.slot());
		List<String> people = onlinePlayers();

		int total = 2;
		for (String name : people) {
			total += chipWidth(name) + CHIP_GAP;
		}
		maxPeopleScroll = Math.max(0, total - (w0 - 2));
		peopleScroll = Math.clamp(peopleScroll, 0, maxPeopleScroll);
		peopleLeft.active = peopleScroll > 0;
		peopleRight.active = peopleScroll < maxPeopleScroll;

		if (people.isEmpty()) {
			Component none = Lang.tr("bettertell.people.none");
			g.text(none, x0 + (w0 - font.width(none)) / 2, stripY + 7, theme.empty(), false);
			return;
		}

		int clipX1 = x0 + 1;
		int clipX2 = x0 + w0 - 1;
		g.enableScissor(clipX1, stripY + 1, clipX2, stripY + STRIP_HEIGHT - 1);
		int x = x0 + 2 - (int) peopleScroll;
		int y = stripY + 2;
		for (String name : people) {
			int w = chipWidth(name);
			if (x + w > clipX1 && x < clipX2) {
				boolean hovered = !menuOpen && mouseX >= Math.max(x, clipX1) && mouseX < Math.min(x + w, clipX2)
					&& mouseY >= y && mouseY < y + 18;
				boolean talking = ConversationManager.get().find(name) != null;
				g.fill(x, y, x + w, y + 18, hovered ? theme.chipHover() : theme.chip());
				if (isShowing(name)) {
					g.outline(x, y, w, 18, theme.rowSelectedOutline());
				}
				g.face(name, x + 3, y + 1, 16);
				g.text(name, x + 22, y + 5, theme.chipText(), true);
				if (talking) {
					g.fill(x + w - 3, y + 1, x + w - 1, y + 3, 0xFF55FF55);
				}
			}
			x += w + CHIP_GAP;
		}
		g.disableScissor();
	}

	private void drawConversationList(Canvas g, int mouseX, int mouseY) {
		List<Conversation> all = listed();
		int innerX = listX + 1;
		int innerY = listY + 1;
		int innerW = listW - 2;
		int innerH = listH - 2;

		int maxList = Math.max(0, all.size() * ROW_HEIGHT - innerH);
		listScroll = Math.clamp(listScroll, 0, maxList);

		if (all.isEmpty()) {
			boolean searching = !search.getValue().isBlank();
			List<FormattedCharSequence> lines = font.split(Lang.tr(searching ? "bettertell.search.none" : "bettertell.empty.none"), innerW - 8);
			int y = innerY + innerH / 2 - lines.size() * 9 / 2;
			for (FormattedCharSequence line : lines) {
				g.centeredText(line, innerX + innerW / 2, y, theme.empty());
				y += 9;
			}
			return;
		}

		g.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);
		int y = innerY - (int) listScroll;
		for (Conversation conversation : all) {
			if (y + ROW_HEIGHT >= innerY && y < innerY + innerH) {
				drawConversationRow(g, conversation, innerX, y, innerW, mouseX, mouseY, innerY, innerH);
			}
			y += ROW_HEIGHT;
		}
		g.disableScissor();
	}

	private void drawConversationRow(Canvas g, Conversation conversation, int x, int y, int w,
									 int mouseX, int mouseY, int clipY, int clipH) {
		boolean isSelected = isShowing(conversation.playerName());
		boolean hovered = !menuOpen && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + ROW_HEIGHT
			&& mouseY >= clipY && mouseY < clipY + clipH;
		if (isSelected) {
			g.fill(x, y, x + w, y + ROW_HEIGHT, theme.rowSelected());
			g.outline(x, y, w, ROW_HEIGHT, theme.rowSelectedOutline());
		} else if (hovered) {
			g.fill(x, y, x + w, y + ROW_HEIGHT, theme.rowHover());
		}

		String name = conversation.playerName();
		g.face(name, x + 3, y + 2, 16);
		if (Platform.get().onlineName(name) != null) {
			g.fill(x + 15, y + 14, x + 20, y + 19, 0xFF000000);
			g.fill(x + 16, y + 15, x + 19, y + 18, 0xFF55FF55);
		}

		// × to close the conversation, shown on the selected or hovered row
		boolean showClose = isSelected || hovered;
		int closeRoom = showClose ? ROW_CLOSE_WIDTH : 0;
		if (showClose) {
			int cx = x + w - ROW_CLOSE_WIDTH;
			boolean overClose = hovered && mouseX >= cx;
			if (overClose) {
				g.fill(cx, y + 4, cx + ROW_CLOSE_WIDTH - 1, y + 16, 0xFFAA0000);
			}
			g.text("×", cx + (ROW_CLOSE_WIDTH - 1 - font.width("×")) / 2, y + 6, overClose ? 0xFFFFFFFF : 0xFFFF7777, true);
		}

		int unread = conversation.unread();
		String badge = unread > 99 ? "99+" : String.valueOf(unread);
		int badgeW = unread > 0 ? font.width(badge) + 6 : 0;

		// Little marks after the name: pinned, muted, blocked
		boolean blocked = ConversationManager.get().isBlocked(name);
		int marksW = (conversation.pinned() ? 8 : 0) + (conversation.muted() ? 8 : 0) + (blocked ? 8 : 0);
		int nameMax = w - 24 - closeRoom - marksW - (badgeW > 0 ? badgeW + 3 : 2);
		String shown = ellipsize(name, nameMax);
		g.text(shown, x + 23, y + 6, blocked ? 0xFFAAAAAA : 0xFFFFFFFF, true);
		int mx = x + 23 + font.width(shown) + 3;
		if (conversation.pinned()) {
			g.text("★", mx, y + 6, PIN, true);
			mx += 8;
		}
		if (conversation.muted()) {
			drawMutedMark(g, mx, y + 6);
			mx += 8;
		}
		if (blocked) {
			g.text("⊘", mx, y + 6, 0xFFFF5555, true);
		}

		if (unread > 0) {
			int bx = x + w - closeRoom - badgeW - 2;
			g.fill(bx, y + 4, bx + badgeW, y + 16, 0xFF3F0000);
			g.fill(bx + 1, y + 5, bx + badgeW - 1, y + 15, 0xFFAA0000);
			g.text(badge, bx + 3, y + 6, 0xFFFFFFFF, true);
		}
	}

	/** A note with a red slash through it. */
	private void drawMutedMark(Canvas g, int x, int y) {
		g.text("♪", x, y, 0xFFBBBBBB, true);
		for (int i = 0; i < 7; i++) {
			g.fill(x + i, y + 7 - i, x + i + 1, y + 8 - i, 0xFFFF5555);
		}
	}

	private void drawHeader(Canvas g) {
		if (selected == null) {
			g.text(Lang.tr("bettertell.header.none"), rightX + 2, headerY + 6, theme.label(), false);
			return;
		}
		Conversation conversation = conversation();
		g.face(selected, rightX + 2, headerY + 2, 16);
		String title = ellipsize(selected, rightW - 24 - 24 - 10);
		g.text(title, rightX + 22, headerY + 1, theme.label(), false);
		if (conversation != null && conversation.pinned()) {
			g.text("★", rightX + 22 + font.width(title) + 3, headerY + 1, PIN, true);
		}
		int x = rightX + 22;
		if (selectedBlocked()) {
			g.text(Lang.tr("bettertell.status.blocked"), x, headerY + 11, 0xFFFF5555, false);
			return;
		}
		boolean online = Platform.get().onlineName(selected) != null;
		Component status = Lang.tr(online ? "bettertell.status.online" : "bettertell.status.offline");
		g.text(status, x, headerY + 11, online ? theme.online() : theme.offline(), false);
		if (conversation != null && conversation.muted()) {
			x += font.width(status);
			Component muted = Lang.tr("bettertell.status.muted");
			g.text(" · ", x, headerY + 11, theme.labelMuted(), false);
			g.text(muted, x + font.width(" · "), headerY + 11, theme.labelMuted(), false);
		}
	}

	private String ellipsize(String text, int maxWidth) {
		return font.width(text) > maxWidth ? font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("…"))) + "…" : text;
	}

	/** A red or grey box at the bottom of the log; returns its height. */
	private int drawBanner(Canvas g, int innerX, int bottomY, int innerW, Component title, Component detail,
						   int fill, int border, int titleColor, int detailColor) {
		List<FormattedCharSequence> titleLines = font.split(title, innerW - 10);
		List<FormattedCharSequence> detailLines = font.split(detail, innerW - 10);
		int bannerH = (titleLines.size() + detailLines.size()) * 9 + 7;
		int by = bottomY - bannerH;
		g.fill(innerX + 2, by, innerX + innerW - 2, by + bannerH - 2, border);
		g.fill(innerX + 3, by + 1, innerX + innerW - 3, by + bannerH - 3, fill);
		int ty = by + 3;
		for (FormattedCharSequence line : titleLines) {
			g.text(line, innerX + 6, ty, titleColor, true);
			ty += 9;
		}
		for (FormattedCharSequence line : detailLines) {
			g.text(line, innerX + 6, ty, detailColor, false);
			ty += 9;
		}
		return bannerH;
	}

	private void drawMessages(Canvas g) {
		lineHits.clear();
		bubbleHits.clear();
		int innerX = logX + 1;
		int innerY = logY + 1;
		int innerW = logW - 2;
		int innerH = logH - 2;
		int centerX = innerX + innerW / 2;

		Conversation conversation = conversation();
		if (conversation == null) {
			maxMessageScroll = 0;
			drawCentered(g, Lang.tr("bettertell.empty.select"), centerX, innerY + innerH / 2, innerW - 16);
			return;
		}

		// Warnings at the bottom: you blocked this player, or the server refused your last message
		if (selectedBlocked()) {
			innerH -= drawBanner(g, innerX, innerY + innerH, innerW,
				Lang.tr("bettertell.blocked.you", conversation.playerName()), Lang.tr("bettertell.blocked.you.hint"),
				BLOCK_BANNER, BLOCK_BANNER_BORDER, 0xFFFF7777, 0xFFCCCCCC);
		} else {
			ChatMessage refused = conversation.refusedMessage();
			if (refused != null) {
				innerH -= drawBanner(g, innerX, innerY + innerH, innerW,
					Lang.tr("bettertell.blocked", conversation.playerName()), Lang.tr("bettertell.blocked.reason", refused.failure),
					BANNER, BANNER_BORDER, FAILED, BANNER_REASON);
			}
		}

		List<ChatMessage> messages = conversation.messages();
		if (messages.isEmpty()) {
			maxMessageScroll = 0;
			drawCentered(g, Lang.tr("bettertell.empty.messages", conversation.playerName()), centerX, innerY + innerH / 2, innerW - 16);
			return;
		}

		int scrollbarW = 8;
		int areaW = innerW - scrollbarW - 9;
		int bubbleMax = Math.max(60, (int) (areaW * 0.78));
		int textMax = bubbleMax - 8;
		long now = System.currentTimeMillis();
		String query = search.getValue().strip();

		// Measure
		int total = 4;
		int[] heights = new int[messages.size()];
		boolean[] headers = new boolean[messages.size()];
		boolean[] newDays = new boolean[messages.size()];
		for (int i = 0; i < messages.size(); i++) {
			ChatMessage message = messages.get(i);
			ChatMessage previous = i > 0 ? messages.get(i - 1) : null;
			newDays[i] = previous == null || !day(previous.timestamp).equals(day(message.timestamp));
			headers[i] = newDays[i] || previous.outgoing != message.outgoing
				|| message.timestamp - previous.timestamp > GROUP_GAP_MS;
			Wrapped wrapped = wrap(message, textMax);
			int h = wrapped.lines.size() * 9 + 6 + (headers[i] ? 11 : 0) + (i > 0 ? (headers[i] ? 5 : 2) : 0)
				+ (message.isFailed() ? 11 : 0) + (newDays[i] ? DAY_HEIGHT : 0);
			heights[i] = h;
			total += h;
		}
		total += 4;
		if (wrapCache.size() > messages.size() + 64) {
			wrapCache.clear();
		}

		maxMessageScroll = Math.max(0, total - innerH);
		// A new search, or another conversation picked during one: bring the newest match into view.
		String matchKey = query.isEmpty() ? "" : conversation.playerName() + "\n" + query;
		if (!matchKey.equals(lastMatchKey)) {
			lastMatchKey = matchKey;
			int before = 4;
			int found = -1;
			int foundBefore = 0;
			for (int i = 0; i < messages.size(); i++) {
				if (!query.isEmpty() && Search.contains(messages.get(i).text, query)) {
					found = i;
					foundBefore = before;
				}
				before += heights[i];
			}
			if (found >= 0) {
				messageScroll = total - 4 - foundBefore - heights[found] / 2.0 - innerH / 2.0;
			}
		}
		messageScroll = Math.clamp(messageScroll, 0, maxMessageScroll);

		g.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);
		int y = innerY + innerH - total + (int) messageScroll + 4;
		for (int i = 0; i < messages.size(); i++) {
			int h = heights[i];
			if (y + h >= innerY && y < innerY + innerH) {
				drawMessage(g, conversation, messages.get(i), headers[i], newDays[i], i > 0,
					innerX + 4, y, areaW, textMax, now, query, innerY, innerY + innerH);
			}
			y += h;
		}
		g.disableScissor();

		if (maxMessageScroll > 0) {
			int trackX = innerX + innerW - scrollbarW + 1;
			int trackTop = innerY + 2;
			int trackH = innerH - 4;
			int thumbH = Math.max(16, trackH * innerH / total);
			int thumbY = trackTop + (int) ((trackH - thumbH) * (1.0 - messageScroll / maxMessageScroll));
			g.scroller(trackX, trackTop, trackH, thumbY, thumbH);
		}

		if (now < copiedUntil) {
			Component copied = Lang.tr("bettertell.copied");
			int w = font.width(copied) + 10;
			int cx = innerX + (innerW - w) / 2;
			int cy = innerY + 4;
			g.fill(cx, cy, cx + w, cy + 14, 0xFF3F7F3F);
			g.fill(cx + 1, cy + 1, cx + w - 1, cy + 13, 0xFF1D3B1D);
			g.text(copied, cx + 5, cy + 3, TEXT, true);
		}
	}

	private void drawMessage(Canvas g, Conversation conversation, ChatMessage message, boolean header, boolean newDay,
							 boolean spaced, int x, int y, int areaW, int textMax, long now, String query,
							 int clipTop, int clipBottom) {
		if (spaced) {
			y += header ? 5 : 2;
		}
		if (newDay) {
			drawDaySeparator(g, x, y + 2, areaW, message.timestamp);
			y += DAY_HEIGHT;
		}
		Wrapped wrapped = wrap(message, textMax);
		int bubbleW = wrapped.maxLineWidth + 8;
		int bubbleX = message.outgoing ? x + areaW - bubbleW : x;

		if (header) {
			Component name = message.outgoing
				? Lang.tr("bettertell.you")
				: Component.literal(conversation.playerName());
			String time = TIME_FORMAT.format(Instant.ofEpochMilli(message.timestamp).atZone(ZoneId.systemDefault()));
			int nameColor = message.outgoing ? bubble.label() : NAME_IN;
			if (message.outgoing) {
				int timeW = font.width(time);
				g.text(name, x + areaW - font.width(name), y, nameColor, true);
				g.text(time, x + areaW - font.width(name) - 4 - timeW, y, TIME, true);
			} else {
				g.text(name, x, y, nameColor, true);
				g.text(time, x + font.width(name) + 4, y, TIME, true);
			}
			y += 11;
		}

		int bubbleH = wrapped.lines.size() * 9 + 6;
		boolean failed = message.isFailed();
		boolean match = !query.isEmpty() && Search.contains(message.text, query);
		int border = match ? MATCH_BORDER : failed ? BUBBLE_FAILED_BORDER : message.outgoing ? bubble.border() : BUBBLE_IN_BORDER;
		int fill = failed ? BUBBLE_FAILED : message.outgoing ? bubble.fill() : BUBBLE_IN;
		g.fill(bubbleX, y, bubbleX + bubbleW, y + bubbleH, border);
		g.fill(bubbleX + 1, y + 1, bubbleX + bubbleW - 1, y + bubbleH - 1, fill);
		if (y + bubbleH > clipTop && y < clipBottom) {
			bubbleHits.add(new BubbleHit(bubbleX, Math.max(y, clipTop), bubbleW, Math.min(y + bubbleH, clipBottom) - Math.max(y, clipTop), message));
		}

		int color = message.isPending(now) ? TEXT_PENDING : TEXT;
		int ty = y + 3;
		for (FormattedCharSequence line : wrapped.lines) {
			g.text(line, bubbleX + 4, ty, color, true);
			if (ty >= clipTop && ty + 9 <= clipBottom) {
				lineHits.add(new LineHit(bubbleX + 4, ty, line));
			}
			ty += 9;
		}
		if (failed) {
			Component label = Lang.tr("bettertell.failed");
			g.text(label, bubbleX + bubbleW - font.width(label), y + bubbleH + 2, FAILED, true);
		}
	}

	/** "Today", "Yesterday" or the date, between two lines. */
	private void drawDaySeparator(Canvas g, int x, int y, int areaW, long timestamp) {
		LocalDate date = day(timestamp);
		LocalDate today = LocalDate.now();
		Component label = date.equals(today) ? Lang.tr("bettertell.day.today")
			: date.equals(today.minusDays(1)) ? Lang.tr("bettertell.day.yesterday")
			: Component.literal(DATE_FORMAT.format(date));
		int w = font.width(label);
		int cx = x + areaW / 2;
		g.fill(x + 4, y + 4, cx - w / 2 - 6, y + 5, DAY_LINE);
		g.fill(cx + w / 2 + 6, y + 4, x + areaW - 4, y + 5, DAY_LINE);
		g.text(label, cx - w / 2, y, TIME, false);
	}

	private static LocalDate day(long timestamp) {
		return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate();
	}

	private Wrapped wrap(ChatMessage message, int width) {
		Wrapped cached = wrapCache.get(message);
		if (cached != null && cached.width == width && cached.text.equals(message.text)) {
			return cached;
		}
		List<FormattedCharSequence> lines = font.split(withLinks(message.text), width);
		if (lines.isEmpty()) {
			lines = List.of(FormattedCharSequence.EMPTY);
		}
		int max = 0;
		for (FormattedCharSequence line : lines) {
			max = Math.max(max, font.width(line));
		}
		Wrapped wrapped = new Wrapped(width, message.text, lines, max);
		wrapCache.put(message, wrapped);
		return wrapped;
	}

	/** The message with its links underlined in blue; the link itself rides along as the style's insertion. */
	private static Component withLinks(String text) {
		Matcher matcher = URL.matcher(text);
		if (!matcher.find()) {
			return Component.literal(text);
		}
		MutableComponent result = Component.empty();
		int last = 0;
		do {
			if (matcher.start() > last) {
				result.append(Component.literal(text.substring(last, matcher.start())));
			}
			String url = matcher.group();
			result.append(Component.literal(url).withStyle(Style.EMPTY
				.withColor(TextColor.fromRgb(LINK))
				.withUnderlined(true)
				.withInsertion(url)));
			last = matcher.end();
		} while (matcher.find());
		if (last < text.length()) {
			result.append(Component.literal(text.substring(last)));
		}
		return result;
	}

	private void drawCentered(Canvas g, Component text, int centerX, int centerY, int maxWidth) {
		List<FormattedCharSequence> lines = font.split(text, maxWidth);
		int y = centerY - lines.size() * 9 / 2;
		for (FormattedCharSequence line : lines) {
			g.centeredText(line, centerX, y, 0xFF9F9F9F);
			y += 9;
		}
	}
}
