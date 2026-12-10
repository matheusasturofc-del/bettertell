package io.github.bettertell.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** {@link Canvas} over the 1.21.10 GuiGraphics. */
public final class CanvasImpl implements Canvas {
	private static final ResourceLocation SCROLLER = ResourceLocation.withDefaultNamespace("widget/scroller");
	private static final ResourceLocation SCROLLER_BACKGROUND = ResourceLocation.withDefaultNamespace("widget/scroller_background");

	private final GuiGraphics g;
	private final Font font;

	public CanvasImpl(GuiGraphics g, Font font) {
		this.g = g;
		this.font = font;
	}

	@Override
	public void fill(int x1, int y1, int x2, int y2, int color) {
		g.fill(x1, y1, x2, y2, color);
	}

	@Override
	public void outline(int x, int y, int width, int height, int color) {
		// This version has no renderOutline: four 1-pixel edges.
		g.fill(x, y, x + width, y + 1, color);
		g.fill(x, y + height - 1, x + width, y + height, color);
		g.fill(x, y + 1, x + 1, y + height - 1, color);
		g.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
	}

	@Override
	public void text(String text, int x, int y, int color, boolean shadow) {
		g.drawString(font, text, x, y, color, shadow);
	}

	@Override
	public void text(Component text, int x, int y, int color, boolean shadow) {
		g.drawString(font, text, x, y, color, shadow);
	}

	@Override
	public void text(FormattedCharSequence text, int x, int y, int color, boolean shadow) {
		g.drawString(font, text, x, y, color, shadow);
	}

	@Override
	public void centeredText(FormattedCharSequence text, int centerX, int y, int color) {
		g.drawCenteredString(font, text, centerX, y, color);
	}

	@Override
	public void face(String playerName, int x, int y, int size) {
		PlayerFaceRenderer.draw(g, Skins.of(playerName), x, y, size);
	}

	@Override
	public void scroller(int x, int y, int trackHeight, int handleY, int handleHeight) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLER_BACKGROUND, x, y, 6, trackHeight);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLER, x, handleY, 6, handleHeight);
	}

	@Override
	public void enableScissor(int x1, int y1, int x2, int y2) {
		g.enableScissor(x1, y1, x2, y2);
	}

	@Override
	public void disableScissor() {
		g.disableScissor();
	}
}
