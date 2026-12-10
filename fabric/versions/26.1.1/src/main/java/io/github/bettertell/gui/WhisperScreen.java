package io.github.bettertell.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Minecraft 26.1.1 screen: forwards everything to the shared {@link WhisperView}. */
public final class WhisperScreen extends Screen implements WidgetHost {
	private static final Identifier LANGUAGE_ICON = Identifier.withDefaultNamespace("icon/language");

	private final WhisperView view;

	public WhisperScreen(String playerName) {
		super(WhisperView.title());
		this.view = new WhisperView(playerName);
	}

	public WhisperView view() {
		return view;
	}

	@Override
	protected void init() {
		setInitialFocus(view.init(this, width, height));
	}

	@Override
	public void tick() {
		view.tick();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		view.render(new CanvasImpl(g, font), mouseX, mouseY);
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		view.renderOverlay(new CanvasImpl(g, font), mouseX, mouseY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return view.keyPressed(event.key()) || super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (view.menuContains(event.x(), event.y())) {
			return view.mouseClicked(event.x(), event.y(), event.button() == InputConstants.MOUSE_BUTTON_RIGHT);
		}
		view.dismissMenu(event.x(), event.y());
		return super.mouseClicked(event, doubleClick) || view.mouseClicked(event.x(), event.y(), event.button() == InputConstants.MOUSE_BUTTON_RIGHT);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		return view.mouseScrolled(mouseX, mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// WidgetHost

	@Override
	public Font font() {
		return font;
	}

	@Override
	public <T extends AbstractWidget> T add(T widget) {
		return addRenderableWidget(widget);
	}

	@Override
	public void focus(AbstractWidget widget) {
		setFocused(widget);
	}

	@Override
	public void rebuild() {
		rebuildWidgets();
	}

	@Override
	public void close() {
		onClose();
	}

	@Override
	public void noTextShadow(EditBox box) {
		box.setTextShadow(false);
	}

	@Override
	public AbstractWidget languageButton(int x, int y, Tooltip tooltip, Runnable onPress) {
		SpriteIconButton button = SpriteIconButton.builder(Component.empty(), b -> onPress.run(), true)
			.sprite(LANGUAGE_ICON, 15, 15)
			.size(20, 20)
			.build();
		button.setPosition(x, y);
		button.setTooltip(tooltip);
		return addRenderableWidget(button);
	}
}
