package io.github.bettertell.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The drawing calls the window uses, implemented per Minecraft version over that version's GUI API. */
public interface Canvas {
	void fill(int x1, int y1, int x2, int y2, int color);

	void outline(int x, int y, int width, int height, int color);

	void text(String text, int x, int y, int color, boolean shadow);

	void text(Component text, int x, int y, int color, boolean shadow);

	void text(FormattedCharSequence text, int x, int y, int color, boolean shadow);

	void centeredText(FormattedCharSequence text, int centerX, int y, int color);

	/** The player's skin face, size x size pixels. */
	void face(String playerName, int x, int y, int size);

	/** Vanilla scroll bar track and handle sprites. */
	void scroller(int x, int y, int trackHeight, int handleY, int handleHeight);

	void enableScissor(int x1, int y1, int x2, int y2);

	void disableScissor();
}
