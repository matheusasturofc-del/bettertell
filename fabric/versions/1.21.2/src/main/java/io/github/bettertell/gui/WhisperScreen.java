package io.github.bettertell.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Minecraft 1.21.2 screen: forwards everything to the shared {@link WhisperView}. */
public final class WhisperScreen extends Screen implements WidgetHost {
	private static final ResourceLocation LANGUAGE_ICON = ResourceLocation.withDefaultNamespace("icon/language");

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
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// Up to 1.21.5 Screen.render draws the blurred background itself, which would cover the
		// window: draw it first here, and skip it inside super.render (see renderBackground below).
		super.renderBackground(g, mouseX, mouseY, partialTick);
		view.render(new CanvasImpl(g, font), mouseX, mouseY);
		super.render(g, mouseX, mouseY, partialTick);
		view.renderOverlay(new CanvasImpl(g, font), mouseX, mouseY);
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		return view.keyPressed(key) || super.keyPressed(key, scanCode, modifiers);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (view.menuContains(mouseX, mouseY)) {
			return view.mouseClicked(mouseX, mouseY, button == InputConstants.MOUSE_BUTTON_RIGHT);
		}
		view.dismissMenu(mouseX, mouseY);
		return super.mouseClicked(mouseX, mouseY, button) || view.mouseClicked(mouseX, mouseY, button == InputConstants.MOUSE_BUTTON_RIGHT);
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
	public AbstractWidget languageButton(int x, int y, Tooltip tooltip, Runnable onPress) {
		SpriteIconButton button = SpriteIconButton.builder(Component.empty(), b -> onPress.run(), true)
			.sprite(LANGUAGE_ICON, 15, 15)
			.size(20, 20)
			.build();
		button.setPosition(x, y);
		button.setTooltip(tooltip);
		return addRenderableWidget(button);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// Already drawn at the start of render().
	}
}
