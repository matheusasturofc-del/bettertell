package io.github.bettertell.gui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.bettertell.BetterTellConfig;
import io.github.bettertell.Lang;
import io.github.bettertell.Platform;
import io.github.bettertell.chat.ChatMessage;
import io.github.bettertell.chat.Conversation;
import io.github.bettertell.chat.ConversationManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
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
import java.util.regex.Pattern;

/**
 * The private-message window, shared by every Minecraft version: layout, widgets, drawing and
 * input handling. Each version's WhisperScreen only forwards its Screen callbacks here.
 * Drawn like a classic inventory: bevelled panel, a strip of the players online on top, the
 * conversation list on the left and the selected conversation on the right.
 */
public final class WhisperView {
	// Message log colours (the same in both themes, like the vanilla chat)
	private static final int BUBBLE_IN = 0xFF2C2C2C;
	private static final int BUBBLE_IN_BORDER = 0xFF5A5A5A;
	private static final int BUBBLE_OUT = 0xFF1D3B1D;
	private static final int BUBBLE_OUT_BORDER = 0xFF3F7F3F;
	private static final int BUBBLE_FAILED = 0xFF3B1414;
	private static final int BUBBLE_FAILED_BORDER = 0xFFAA2A2A;
	private static final int FAILED = 0xFFFF5555;
	private static final int BANNER = 0xFF4A0E0E;
	private static final int BANNER_BORDER = 0xFFAA2A2A;
	private static final int BANNER_REASON = 0xFFE8B8B8;
	private static final int NAME_IN = 0xFFFFFF55;
	private static final int NAME_OUT = 0xFF55FF55;
	private static final int TIME = 0xFF808080;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int TEXT_PENDING = 0xFFAAAAAA;

	private static final Pattern VALID_NAME = Pattern.compile("^[.*]?[A-Za-z0-9_]{1,16}$");
	/** Tab-list entries that are real players (servers also list NPCs and decorations there). */
	private static final Pattern PLAYER_NAME = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM HH:mm");
	private static final long GROUP_GAP_MS = 5 * 60 * 1000;
	private static final int ROW_HEIGHT = 20;
	private static final int ROW_CLOSE_WIDTH = 11;
	private static final int PAD = 7;
	private static final int TOGGLE_WIDTH = 74;
	private static final int STRIP_HEIGHT = 22;
	private static final int ARROW_WIDTH = 14;
	private static final int CHIP_GAP = 3;

	private static String lastSelected;

	private WidgetHost host;
	private Font font;
	private Theme theme = Theme.current();

	private String selected;
	private EditBox input;
	private EditBox newName;
	private Button sendButton;
	private Button peopleLeft;
	private Button peopleRight;

	private int left, top, panelWidth, panelHeight;
	private int stripX, stripY, stripW;
	private int listX, listY, listW, listH;
	private int rightX, rightW, headerY;
	private int logX, logY, logW, logH;
	private int titleMax;

	private double messageScroll;
	private double listScroll;
	private double peopleScroll;
	private int maxMessageScroll;
	private int maxPeopleScroll;
	private int tabIndex = -1;
	private String tabPrefix;

	private final Map<ChatMessage, Wrapped> wrapCache = new IdentityHashMap<>();

	private record Wrapped(int width, String text, List<FormattedCharSequence> lines, int maxLineWidth) {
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
		String keptInput = input != null ? input.getValue() : "";
		String keptName = newName != null ? newName.getValue() : "";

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
		listY = contentY;
		listH = bottom - 24 - listY;

		rightX = listX + listW + 6;
		rightW = right - rightX;
		headerY = contentY;
		logX = rightX;
		logY = contentY + 24;
		logW = rightW;
		logH = bottom - 24 - logY;

		// Top bar, right to left: close, alerts, chat, language, theme
		BetterTellConfig config = BetterTellConfig.get();
		int closeX = right - 20;
		int toastX = closeX - 4 - TOGGLE_WIDTH;
		int chatX = toastX - 4 - TOGGLE_WIDTH;
		int languageX = chatX - 4 - 20;
		int themeX = languageX - 4 - 20;
		titleMax = themeX - 4 - (left + 8);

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

		boolean dark = Theme.isDark();
		Button themeButton = host.add(Button.builder(Component.literal(dark ? "☀" : "☾"), b -> {
			config.theme = Theme.isDark() ? "light" : "dark";
			config.save();
			host.rebuild();
		}).bounds(themeX, top + 6, 20, 20).build());
		themeButton.setTooltip(Tooltip.create(Lang.tr("bettertell.button.theme",
			Lang.tr(dark ? "bettertell.theme.dark" : "bettertell.theme.light"))));

		// Players online
		peopleLeft = host.add(Button.builder(Component.literal("<"), b -> scrollPeople(-1))
			.bounds(stripX, stripY + 1, ARROW_WIDTH, 20).build());
		peopleRight = host.add(Button.builder(Component.literal(">"), b -> scrollPeople(1))
			.bounds(stripX + stripW - ARROW_WIDTH, stripY + 1, ARROW_WIDTH, 20).build());
		peopleLeft.setTooltip(Tooltip.create(Lang.tr("bettertell.people.tooltip")));
		peopleRight.setTooltip(Tooltip.create(Lang.tr("bettertell.people.tooltip")));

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
		host.noTextShadow(box);
		box.setHint(hint(narration));
		return box;
	}

	private Component hint(Component text) {
		return text.copy().withStyle(Style.EMPTY.withColor(TextColor.fromRgb(theme.fieldHint() & 0xFFFFFF)));
	}

	private static Component toggleLabel(String key, boolean on) {
		return Lang.tr(key, on ? "✔" : "✘");
	}

	private void refreshSelection() {
		boolean has = selected != null;
		input.active = has;
		input.setEditable(has);
		sendButton.active = has;
		if (has) {
			int room = 256 - BetterTellConfig.get().command.length() - selected.length() - 2;
			input.setMaxLength(Math.max(1, room));
			input.setHint(hint(Lang.tr("bettertell.input.hint", selected)));
		} else {
			input.setHint(Component.empty());
		}
	}

	private void select(String playerName) {
		selected = playerName;
		lastSelected = playerName;
		messageScroll = 0;
		Conversation conversation = conversation();
		if (conversation != null) {
			conversation.markRead();
		}
		refreshSelection();
		host.focus(input);
	}

	private Conversation conversation() {
		return selected == null ? null : ConversationManager.get().find(selected);
	}

	private void send() {
		if (selected == null) {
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

	/** Closes a conversation (the × on its row) and forgets its messages. */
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
		if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
			if (newName.isFocused()) {
				startNewConversation();
				return true;
			}
			if (input.isFocused()) {
				send();
				return true;
			}
		}
		if (key == InputConstants.KEY_TAB && newName.isFocused()) {
			completeName();
			return true;
		}
		return false;
	}

	/** A click that no widget took. */
	public boolean mouseClicked(double mx, double my) {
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
			List<Conversation> all = ConversationManager.get().sorted();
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
		if (inField(newName, mx, my)) {
			host.focus(newName);
			return true;
		}
		if (selected != null && (inField(input, mx, my) || mx >= logX && mx < logX + logW && my >= logY && my < logY + logH)) {
			host.focus(input);
			return true;
		}
		return false;
	}

	private static boolean inField(EditBox box, double mx, double my) {
		return mx >= box.getX() - 4 && mx < box.getX() + box.getWidth() + 4 && my >= box.getY() - 6 && my < box.getY() + 14;
	}

	public boolean mouseScrolled(double mx, double my, double scrollY) {
		if (my >= stripY && my < stripY + STRIP_HEIGHT && mx >= stripX && mx < stripX + stripW) {
			peopleScroll = Math.clamp(peopleScroll - scrollY * 30, 0, maxPeopleScroll);
			return true;
		}
		if (mx >= logX && mx < logX + logW && my >= logY && my < logY + logH) {
			messageScroll = Math.clamp(messageScroll + scrollY * 18, 0, maxMessageScroll);
			return true;
		}
		if (mx >= listX && mx < listX + listW && my >= listY && my < listY + listH) {
			int maxList = Math.max(0, ConversationManager.get().sorted().size() * ROW_HEIGHT - (listH - 2));
			listScroll = Math.clamp(listScroll - scrollY * ROW_HEIGHT, 0, maxList);
			return true;
		}
		return false;
	}

	// ---------------------------------------------------------------- drawing

	/** Draws everything except the widgets; call before the screen draws its widgets. */
	public void render(Canvas g, int mouseX, int mouseY) {
		drawPanel(g, left, top, panelWidth, panelHeight);

		String titleText = title().getString();
		if (font.width(titleText) > titleMax) {
			titleText = font.plainSubstrByWidth(titleText, Math.max(0, titleMax - font.width("…"))) + "…";
		}
		g.text(titleText, left + 8, top + 12, theme.label(), false);

		drawPeople(g, mouseX, mouseY);
		drawInset(g, listX, listY, listW, listH, theme.slot());
		drawInset(g, logX, logY, logW, logH, theme.log());
		drawField(g, newName);
		drawField(g, input);

		drawConversationList(g, mouseX, mouseY);
		drawHeader(g);
		drawMessages(g);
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

	/** The frame of a text box: white in the light theme, dark in the dark one. */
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
				boolean hovered = mouseX >= Math.max(x, clipX1) && mouseX < Math.min(x + w, clipX2)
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
		List<Conversation> all = ConversationManager.get().sorted();
		int innerX = listX + 1;
		int innerY = listY + 1;
		int innerW = listW - 2;
		int innerH = listH - 2;

		int maxList = Math.max(0, all.size() * ROW_HEIGHT - innerH);
		listScroll = Math.clamp(listScroll, 0, maxList);

		if (all.isEmpty()) {
			List<FormattedCharSequence> lines = font.split(Lang.tr("bettertell.empty.none"), innerW - 8);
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
		boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + ROW_HEIGHT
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
		int nameMax = w - 24 - closeRoom - (badgeW > 0 ? badgeW + 3 : 2);
		g.text(ellipsize(name, nameMax), x + 23, y + 6, 0xFFFFFFFF, true);

		if (unread > 0) {
			int bx = x + w - closeRoom - badgeW - 2;
			g.fill(bx, y + 4, bx + badgeW, y + 16, 0xFF3F0000);
			g.fill(bx + 1, y + 5, bx + badgeW - 1, y + 15, 0xFFAA0000);
			g.text(badge, bx + 3, y + 6, 0xFFFFFFFF, true);
		}
	}

	private void drawHeader(Canvas g) {
		if (selected == null) {
			g.text(Lang.tr("bettertell.header.none"), rightX + 2, headerY + 6, theme.label(), false);
			return;
		}
		g.face(selected, rightX + 2, headerY + 2, 16);
		g.text(ellipsize(selected, rightW - 24), rightX + 22, headerY + 1, theme.label(), false);
		boolean online = Platform.get().onlineName(selected) != null;
		Component status = Lang.tr(online ? "bettertell.status.online" : "bettertell.status.offline");
		g.text(status, rightX + 22, headerY + 11, online ? theme.online() : theme.offline(), false);
	}

	private String ellipsize(String text, int maxWidth) {
		return font.width(text) > maxWidth ? font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("…"))) + "…" : text;
	}

	private void drawMessages(Canvas g) {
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
		List<ChatMessage> messages = conversation.messages();
		if (messages.isEmpty()) {
			maxMessageScroll = 0;
			drawCentered(g, Lang.tr("bettertell.empty.messages", conversation.playerName()), centerX, innerY + innerH / 2, innerW - 16);
			return;
		}

		// Warning when the server refused the last message we sent
		ChatMessage refused = conversation.refusedMessage();
		if (refused != null) {
			List<FormattedCharSequence> title = font.split(Lang.tr("bettertell.blocked", conversation.playerName()), innerW - 10);
			List<FormattedCharSequence> reason = font.split(Lang.tr("bettertell.blocked.reason", refused.failure), innerW - 10);
			int bannerH = (title.size() + reason.size()) * 9 + 7;
			int by = innerY + innerH - bannerH;
			g.fill(innerX + 2, by, innerX + innerW - 2, by + bannerH - 2, BANNER_BORDER);
			g.fill(innerX + 3, by + 1, innerX + innerW - 3, by + bannerH - 3, BANNER);
			int ty = by + 3;
			for (FormattedCharSequence line : title) {
				g.text(line, innerX + 6, ty, FAILED, true);
				ty += 9;
			}
			for (FormattedCharSequence line : reason) {
				g.text(line, innerX + 6, ty, BANNER_REASON, false);
				ty += 9;
			}
			innerH -= bannerH;
		}

		int scrollbarW = 8;
		int areaW = innerW - scrollbarW - 9;
		int bubbleMax = Math.max(60, (int) (areaW * 0.78));
		int textMax = bubbleMax - 8;
		long now = System.currentTimeMillis();

		// Measure
		int total = 4;
		int[] heights = new int[messages.size()];
		boolean[] headers = new boolean[messages.size()];
		for (int i = 0; i < messages.size(); i++) {
			ChatMessage message = messages.get(i);
			ChatMessage previous = i > 0 ? messages.get(i - 1) : null;
			headers[i] = previous == null || previous.outgoing != message.outgoing
				|| message.timestamp - previous.timestamp > GROUP_GAP_MS;
			Wrapped wrapped = wrap(message, textMax);
			int h = wrapped.lines.size() * 9 + 6 + (headers[i] ? 11 : 0) + (i > 0 ? (headers[i] ? 5 : 2) : 0)
				+ (message.isFailed() ? 11 : 0);
			heights[i] = h;
			total += h;
		}
		total += 4;
		if (wrapCache.size() > messages.size() + 64) {
			wrapCache.clear();
		}

		maxMessageScroll = Math.max(0, total - innerH);
		messageScroll = Math.clamp(messageScroll, 0, maxMessageScroll);

		g.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);
		int y = innerY + innerH - total + (int) messageScroll + 4;
		for (int i = 0; i < messages.size(); i++) {
			int h = heights[i];
			if (y + h >= innerY && y < innerY + innerH) {
				drawMessage(g, conversation, messages.get(i), headers[i], i > 0, innerX + 4, y, areaW, textMax, now);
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
	}

	private void drawMessage(Canvas g, Conversation conversation, ChatMessage message, boolean header,
							 boolean spaced, int x, int y, int areaW, int textMax, long now) {
		if (spaced) {
			y += header ? 5 : 2;
		}
		Wrapped wrapped = wrap(message, textMax);
		int bubbleW = wrapped.maxLineWidth + 8;
		int bubbleX = message.outgoing ? x + areaW - bubbleW : x;

		if (header) {
			Component name = message.outgoing
				? Lang.tr("bettertell.you")
				: Component.literal(conversation.playerName());
			String time = formatTime(message.timestamp);
			int nameColor = message.outgoing ? NAME_OUT : NAME_IN;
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
		int border = failed ? BUBBLE_FAILED_BORDER : message.outgoing ? BUBBLE_OUT_BORDER : BUBBLE_IN_BORDER;
		int fill = failed ? BUBBLE_FAILED : message.outgoing ? BUBBLE_OUT : BUBBLE_IN;
		g.fill(bubbleX, y, bubbleX + bubbleW, y + bubbleH, border);
		g.fill(bubbleX + 1, y + 1, bubbleX + bubbleW - 1, y + bubbleH - 1, fill);

		int color = message.isPending(now) ? TEXT_PENDING : TEXT;
		int ty = y + 3;
		for (FormattedCharSequence line : wrapped.lines) {
			g.text(line, bubbleX + 4, ty, color, true);
			ty += 9;
		}
		if (failed) {
			Component label = Lang.tr("bettertell.failed");
			g.text(label, bubbleX + bubbleW - font.width(label), y + bubbleH + 2, FAILED, true);
		}
	}

	private Wrapped wrap(ChatMessage message, int width) {
		Wrapped cached = wrapCache.get(message);
		if (cached != null && cached.width == width && cached.text.equals(message.text)) {
			return cached;
		}
		List<FormattedCharSequence> lines = font.split(Component.literal(message.text), width);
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

	private void drawCentered(Canvas g, Component text, int centerX, int centerY, int maxWidth) {
		List<FormattedCharSequence> lines = font.split(text, maxWidth);
		int y = centerY - lines.size() * 9 / 2;
		for (FormattedCharSequence line : lines) {
			g.centeredText(line, centerX, y, 0xFF9F9F9F);
			y += 9;
		}
	}

	private static String formatTime(long timestamp) {
		var zoned = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault());
		return zoned.toLocalDate().equals(LocalDate.now()) ? TIME_FORMAT.format(zoned) : DATE_TIME_FORMAT.format(zoned);
	}
}
