package io.github.bettertell.gui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.bettertell.BetterTellConfig;
import io.github.bettertell.Lang;
import io.github.bettertell.chat.ChatMessage;
import io.github.bettertell.chat.Conversation;
import io.github.bettertell.chat.ConversationManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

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
 * The private-message window, drawn like a classic inventory: grey bevelled panel, slot-style
 * conversation list on the left and the selected conversation on the right.
 */
public final class WhisperScreen extends Screen {
	// Classic container palette
	private static final int PANEL = 0xFFC6C6C6;
	private static final int PANEL_LIGHT = 0xFFFFFFFF;
	private static final int PANEL_SHADOW = 0xFF555555;
	private static final int OUTLINE = 0xFF000000;
	private static final int SLOT = 0xFF8B8B8B;
	private static final int SLOT_SHADOW = 0xFF373737;
	private static final int LABEL = 0xFF404040;

	private static final int LOG_BACKGROUND = 0xFF000000;
	private static final int BUBBLE_IN = 0xFF2C2C2C;
	private static final int BUBBLE_IN_BORDER = 0xFF5A5A5A;
	private static final int BUBBLE_OUT = 0xFF1D3B1D;
	private static final int BUBBLE_OUT_BORDER = 0xFF3F7F3F;
	private static final int NAME_IN = 0xFFFFFF55;
	private static final int NAME_OUT = 0xFF55FF55;
	private static final int TIME = 0xFF808080;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int TEXT_PENDING = 0xFFAAAAAA;

	private static final Identifier LANGUAGE_ICON = Identifier.withDefaultNamespace("icon/language");
	private static final Identifier SCROLLER = Identifier.withDefaultNamespace("widget/scroller");
	private static final Identifier SCROLLER_BACKGROUND = Identifier.withDefaultNamespace("widget/scroller_background");

	private static final Pattern VALID_NAME = Pattern.compile("^[.*]?[A-Za-z0-9_]{1,16}$");
	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM HH:mm");
	private static final long GROUP_GAP_MS = 5 * 60 * 1000;
	private static final int ROW_HEIGHT = 20;
	private static final int PAD = 7;

	private static String lastSelected;

	private String selected;
	private EditBox input;
	private EditBox newName;
	private Button sendButton;
	private Button clearButton;
	private Button chatButton;
	private Button toastButton;

	private int left, top, panelWidth, panelHeight;
	private int listX, listY, listW, listH;
	private int rightX, rightW, headerY;
	private int logX, logY, logW, logH;

	private double messageScroll;
	private double listScroll;
	private int maxMessageScroll;
	private int tabIndex = -1;
	private String tabPrefix;

	private final Map<ChatMessage, Wrapped> wrapCache = new IdentityHashMap<>();

	private record Wrapped(int width, String text, List<FormattedCharSequence> lines, int maxLineWidth) {
	}

	public WhisperScreen(String playerName) {
		super(Lang.tr("bettertell.title"));
		if (playerName != null) {
			selected = ConversationManager.get().getOrCreate(playerName).playerName();
		} else if (lastSelected != null && ConversationManager.get().find(lastSelected) != null) {
			selected = lastSelected;
		} else {
			List<Conversation> all = ConversationManager.get().sorted();
			selected = all.isEmpty() ? null : all.get(0).playerName();
		}
	}

	/** True when this window has the conversation with that player open. */
	public boolean isShowing(String playerName) {
		return selected != null && selected.equalsIgnoreCase(playerName);
	}

	@Override
	protected void init() {
		String keptInput = input != null ? input.getValue() : "";
		String keptName = newName != null ? newName.getValue() : "";

		panelWidth = Math.min(width - 16, 460);
		panelHeight = Math.min(height - 16, 300);
		left = (width - panelWidth) / 2;
		top = (height - panelHeight) / 2;
		int bottom = top + panelHeight - PAD;
		int contentY = top + 30;

		listW = Mth.clamp((int) (panelWidth * 0.3), 90, 130);
		listX = left + PAD;
		listY = contentY;
		listH = bottom - 24 - listY;

		rightX = listX + listW + 6;
		rightW = left + panelWidth - PAD - rightX;
		headerY = contentY;
		logX = rightX;
		logY = contentY + 24;
		logW = rightW;
		logH = bottom - 24 - logY;

		BetterTellConfig config = BetterTellConfig.get();

		toastButton = addRenderableWidget(Button.builder(toggleLabel("bettertell.button.toasts", config.toasts), b -> {
			config.toasts = !config.toasts;
			config.save();
			b.setMessage(toggleLabel("bettertell.button.toasts", config.toasts));
		}).bounds(left + panelWidth - PAD - 74, top + 6, 74, 20).build());
		toastButton.setTooltip(Tooltip.create(Lang.tr("bettertell.button.toasts.tooltip")));

		chatButton = addRenderableWidget(Button.builder(toggleLabel("bettertell.button.chat", !config.hideInChat), b -> {
			config.hideInChat = !config.hideInChat;
			config.save();
			b.setMessage(toggleLabel("bettertell.button.chat", !config.hideInChat));
		}).bounds(left + panelWidth - PAD - 74 - 4 - 74, top + 6, 74, 20).build());
		chatButton.setTooltip(Tooltip.create(Lang.tr("bettertell.button.chat.tooltip")));

		SpriteIconButton languageButton = addRenderableWidget(SpriteIconButton.builder(
				Lang.tr("bettertell.button.language", Lang.displayName(config.language)), b -> {
					config.language = Lang.next(config.language);
					config.save();
					rebuildWidgets();
				}, true)
			.sprite(LANGUAGE_ICON, 15, 15)
			.size(20, 20)
			.build());
		languageButton.setPosition(left + panelWidth - PAD - 74 - 4 - 74 - 4 - 20, top + 6);
		languageButton.setTooltip(Tooltip.create(Lang.tr("bettertell.button.language", Lang.displayName(config.language))));

		clearButton = addRenderableWidget(Button.builder(Lang.tr("bettertell.button.clear"), b -> clearSelected())
			.bounds(rightX + rightW - 50, headerY, 50, 20).build());
		clearButton.setTooltip(Tooltip.create(Lang.tr("bettertell.button.clear.tooltip")));

		newName = new EditBox(font, listX, bottom - 20, listW - 22, 20, Lang.tr("bettertell.new.hint"));
		newName.setMaxLength(17);
		newName.setHint(Lang.tr("bettertell.new.hint"));
		newName.setValue(keptName);
		newName.setTooltip(Tooltip.create(Lang.tr("bettertell.new.tooltip")));
		newName.setResponder(s -> tabIndex = -1);
		addRenderableWidget(newName);

		Button plus = addRenderableWidget(Button.builder(Component.literal("+"), b -> startNewConversation())
			.bounds(listX + listW - 20, bottom - 20, 20, 20).build());
		plus.setTooltip(Tooltip.create(Lang.tr("bettertell.new.tooltip")));

		input = new EditBox(font, rightX, bottom - 20, rightW - 58, 20, Lang.tr("bettertell.input.narration"));
		input.setValue(keptInput);
		addRenderableWidget(input);

		sendButton = addRenderableWidget(Button.builder(Lang.tr("bettertell.button.send"), b -> send())
			.bounds(rightX + rightW - 54, bottom - 20, 54, 20).build());

		refreshSelection();
		setInitialFocus(selected != null ? input : newName);
	}

	private static Component toggleLabel(String key, boolean on) {
		return Lang.tr(key, on ? "✔" : "✘");
	}

	private void refreshSelection() {
		boolean has = selected != null;
		input.active = has;
		input.setEditable(has);
		sendButton.active = has;
		clearButton.active = has;
		if (has) {
			int room = 256 - BetterTellConfig.get().command.length() - selected.length() - 2;
			input.setMaxLength(Math.max(1, room));
			input.setHint(Lang.tr("bettertell.input.hint", selected));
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
		setFocused(input);
	}

	private Conversation conversation() {
		return selected == null ? null : ConversationManager.get().find(selected);
	}

	private void send() {
		if (selected == null) {
			return;
		}
		String text = input.getValue().strip();
		ClientPacketListener connection = minecraft.getConnection();
		if (text.isEmpty() || connection == null) {
			return;
		}
		connection.sendCommand(BetterTellConfig.get().command + " " + selected + " " + text);
		ConversationManager.get().sentFromWindow(selected, text);
		input.setValue("");
		messageScroll = 0;
	}

	private void startNewConversation() {
		String name = newName.getValue().strip();
		if (!VALID_NAME.matcher(name).matches()) {
			return;
		}
		PlayerInfo online = Skins.online(name);
		if (online != null) {
			name = online.getProfile().name();
		}
		ConversationManager.get().getOrCreate(name);
		newName.setValue("");
		select(ConversationManager.get().find(name).playerName());
	}

	private void clearSelected() {
		Conversation conversation = conversation();
		if (conversation == null) {
			return;
		}
		ConversationManager.get().remove(conversation);
		List<Conversation> rest = ConversationManager.get().sorted();
		selected = null;
		if (rest.isEmpty()) {
			lastSelected = null;
			refreshSelection();
			setFocused(newName);
		} else {
			select(rest.get(0).playerName());
		}
	}

	/** Tab in the name box cycles through online players that start with what was typed. */
	private void completeName() {
		ClientPacketListener connection = minecraft.getConnection();
		if (connection == null) {
			return;
		}
		if (tabIndex < 0) {
			tabPrefix = newName.getValue().toLowerCase(Locale.ROOT);
		}
		List<String> matches = new ArrayList<>();
		String own = minecraft.player != null ? minecraft.player.getGameProfile().name() : "";
		for (PlayerInfo info : connection.getOnlinePlayers()) {
			String name = info.getProfile().name();
			if (name.toLowerCase(Locale.ROOT).startsWith(tabPrefix) && !name.equalsIgnoreCase(own)) {
				matches.add(name);
			}
		}
		if (matches.isEmpty()) {
			return;
		}
		matches.sort(String.CASE_INSENSITIVE_ORDER);
		int next = (tabIndex + 1) % matches.size();
		newName.setValue(matches.get(next));
		tabIndex = next;
	}

	@Override
	public void tick() {
		Conversation conversation = conversation();
		if (conversation != null && conversation.unread() > 0) {
			conversation.markRead();
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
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
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		double mx = event.x();
		double my = event.y();
		if (mx >= listX + 1 && mx < listX + listW - 1 && my >= listY + 1 && my < listY + listH - 1) {
			int index = (int) ((my - listY - 1 + listScroll) / ROW_HEIGHT);
			List<Conversation> all = ConversationManager.get().sorted();
			if (index >= 0 && index < all.size()) {
				select(all.get(index).playerName());
				return true;
			}
		}
		if (selected != null && mx >= logX && mx < logX + logW && my >= logY && my < logY + logH) {
			setFocused(input);
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		if (mx >= logX && mx < logX + logW && my >= logY && my < logY + logH) {
			messageScroll = Mth.clamp(messageScroll + scrollY * 18, 0, maxMessageScroll);
			return true;
		}
		if (mx >= listX && mx < listX + listW && my >= listY && my < listY + listH) {
			int maxList = Math.max(0, ConversationManager.get().sorted().size() * ROW_HEIGHT - (listH - 2));
			listScroll = Mth.clamp(listScroll - scrollY * ROW_HEIGHT, 0, maxList);
			return true;
		}
		return super.mouseScrolled(mx, my, scrollX, scrollY);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ---------------------------------------------------------------- drawing

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		drawPanel(g, left, top, panelWidth, panelHeight);
		int titleMax = left + panelWidth - PAD - 74 - 4 - 74 - 4 - 20 - 4 - (left + 8);
		String titleText = Lang.tr("bettertell.title").getString();
		if (font.width(titleText) > titleMax) {
			titleText = font.plainSubstrByWidth(titleText, Math.max(0, titleMax - font.width("…"))) + "…";
		}
		g.text(font, titleText, left + 8, top + 12, LABEL, false);

		drawInset(g, listX, listY, listW, listH, SLOT);
		drawInset(g, logX, logY, logW, logH, LOG_BACKGROUND);

		drawConversationList(g, mouseX, mouseY);
		drawHeader(g);
		drawMessages(g);

		super.extractRenderState(g, mouseX, mouseY, partialTick);
	}

	/** The classic bevelled container window. */
	private static void drawPanel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
		g.fill(x + 2, y + 1, x + w - 3, y + 3, PANEL_LIGHT);
		g.fill(x + 1, y + 2, x + 3, y + h - 3, PANEL_LIGHT);
		g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, PANEL_SHADOW);
		g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, PANEL_SHADOW);
		g.fill(x + 2, y, x + w - 2, y + 1, OUTLINE);
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, OUTLINE);
		g.fill(x, y + 2, x + 1, y + h - 2, OUTLINE);
		g.fill(x + w - 1, y + 2, x + w, y + h - 2, OUTLINE);
		g.fill(x + 1, y + 1, x + 2, y + 2, OUTLINE);
		g.fill(x + w - 2, y + 1, x + w - 1, y + 2, OUTLINE);
		g.fill(x + 1, y + h - 2, x + 2, y + h - 1, OUTLINE);
		g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, OUTLINE);
	}

	/** A sunken area, like an inventory slot. */
	private static void drawInset(GuiGraphicsExtractor g, int x, int y, int w, int h, int inner) {
		g.fill(x, y, x + w, y + h, SLOT_SHADOW);
		g.fill(x + 1, y + 1, x + w, y + h, PANEL_LIGHT);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, inner);
	}

	private void drawConversationList(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		List<Conversation> all = ConversationManager.get().sorted();
		int innerX = listX + 1;
		int innerY = listY + 1;
		int innerW = listW - 2;
		int innerH = listH - 2;

		int maxList = Math.max(0, all.size() * ROW_HEIGHT - innerH);
		listScroll = Mth.clamp(listScroll, 0, maxList);

		if (all.isEmpty()) {
			List<FormattedCharSequence> lines = font.split(Lang.tr("bettertell.empty.none"), innerW - 8);
			int y = innerY + innerH / 2 - lines.size() * 9 / 2;
			for (FormattedCharSequence line : lines) {
				g.centeredText(font, line, innerX + innerW / 2, y, 0xFFE0E0E0);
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

	private void drawConversationRow(GuiGraphicsExtractor g, Conversation conversation, int x, int y, int w,
									 int mouseX, int mouseY, int clipY, int clipH) {
		boolean isSelected = isShowing(conversation.playerName());
		boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + ROW_HEIGHT
			&& mouseY >= clipY && mouseY < clipY + clipH;
		if (isSelected) {
			g.fill(x, y, x + w, y + ROW_HEIGHT, 0xFF6B6B6B);
			g.outline(x, y, w, ROW_HEIGHT, 0xFFFFFFFF);
		} else if (hovered) {
			g.fill(x, y, x + w, y + ROW_HEIGHT, 0x80FFFFFF);
		}

		String name = conversation.playerName();
		PlayerFaceExtractor.extractRenderState(g, Skins.of(name), x + 3, y + 2, 16);
		if (Skins.online(name) != null) {
			g.fill(x + 15, y + 14, x + 20, y + 19, OUTLINE);
			g.fill(x + 16, y + 15, x + 19, y + 18, 0xFF55FF55);
		}

		int unread = conversation.unread();
		String badge = unread > 99 ? "99+" : String.valueOf(unread);
		int badgeW = unread > 0 ? font.width(badge) + 6 : 0;
		int nameMax = w - 24 - (badgeW > 0 ? badgeW + 3 : 2);
		String shown = font.width(name) > nameMax ? font.plainSubstrByWidth(name, nameMax - font.width("…")) + "…" : name;
		g.text(font, shown, x + 23, y + 6, 0xFFFFFFFF, true);

		if (unread > 0) {
			int bx = x + w - badgeW - 2;
			g.fill(bx, y + 4, bx + badgeW, y + 16, 0xFF3F0000);
			g.fill(bx + 1, y + 5, bx + badgeW - 1, y + 15, 0xFFAA0000);
			g.text(font, badge, bx + 3, y + 6, 0xFFFFFFFF, true);
		}
	}

	private void drawHeader(GuiGraphicsExtractor g) {
		if (selected == null) {
			g.text(font, Lang.tr("bettertell.header.none"), rightX + 2, headerY + 6, LABEL, false);
			return;
		}
		PlayerFaceExtractor.extractRenderState(g, Skins.of(selected), rightX + 2, headerY + 2, 16);
		int maxName = rightW - 22 - 56;
		String shown = font.width(selected) > maxName ? font.plainSubstrByWidth(selected, maxName - font.width("…")) + "…" : selected;
		g.text(font, shown, rightX + 22, headerY + 1, LABEL, false);
		boolean online = Skins.online(selected) != null;
		Component status = Lang.tr(online ? "bettertell.status.online" : "bettertell.status.offline");
		g.text(font, status, rightX + 22, headerY + 11, online ? 0xFF00AA00 : 0xFF6F6F6F, false);
	}

	private void drawMessages(GuiGraphicsExtractor g) {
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
			int h = wrapped.lines.size() * 9 + 6 + (headers[i] ? 11 : 0) + (i > 0 ? (headers[i] ? 5 : 2) : 0);
			heights[i] = h;
			total += h;
		}
		total += 4;
		if (wrapCache.size() > messages.size() + 64) {
			wrapCache.clear();
		}

		maxMessageScroll = Math.max(0, total - innerH);
		messageScroll = Mth.clamp(messageScroll, 0, maxMessageScroll);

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
			g.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLER_BACKGROUND, trackX, trackTop, 6, trackH);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLER, trackX, thumbY, 6, thumbH);
		}
	}

	private void drawMessage(GuiGraphicsExtractor g, Conversation conversation, ChatMessage message, boolean header,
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
				g.text(font, name, x + areaW - font.width(name), y, nameColor, true);
				g.text(font, time, x + areaW - font.width(name) - 4 - timeW, y, TIME, true);
			} else {
				g.text(font, name, x, y, nameColor, true);
				g.text(font, time, x + font.width(name) + 4, y, TIME, true);
			}
			y += 11;
		}

		int bubbleH = wrapped.lines.size() * 9 + 6;
		int border = message.outgoing ? BUBBLE_OUT_BORDER : BUBBLE_IN_BORDER;
		int fill = message.outgoing ? BUBBLE_OUT : BUBBLE_IN;
		g.fill(bubbleX, y, bubbleX + bubbleW, y + bubbleH, border);
		g.fill(bubbleX + 1, y + 1, bubbleX + bubbleW - 1, y + bubbleH - 1, fill);

		int color = message.isPending(now) ? TEXT_PENDING : TEXT;
		int ty = y + 3;
		for (FormattedCharSequence line : wrapped.lines) {
			g.text(font, line, bubbleX + 4, ty, color, true);
			ty += 9;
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

	private void drawCentered(GuiGraphicsExtractor g, Component text, int centerX, int centerY, int maxWidth) {
		List<FormattedCharSequence> lines = font.split(text, maxWidth);
		int y = centerY - lines.size() * 9 / 2;
		for (FormattedCharSequence line : lines) {
			g.centeredText(font, line, centerX, y, 0xFF9F9F9F);
			y += 9;
		}
	}

	private static String formatTime(long timestamp) {
		var zoned = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault());
		return zoned.toLocalDate().equals(LocalDate.now()) ? TIME_FORMAT.format(zoned) : DATE_TIME_FORMAT.format(zoned);
	}
}
