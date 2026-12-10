package io.github.bettertell.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;

/** The screen that holds the window's widgets: one small implementation per Minecraft version. */
public interface WidgetHost {
	Font font();

	<T extends AbstractWidget> T add(T widget);

	void focus(AbstractWidget widget);

	/** Recreates all widgets, e.g. after the language changed. */
	void rebuild();

	/** Closes the window. */
	void close();

	/** Draws a text box's text without a shadow, where the Minecraft version allows it. */
	default void noTextShadow(EditBox box) {
	}

	/** The globe icon button (its sprite id type differs between versions). */
	AbstractWidget languageButton(int x, int y, Tooltip tooltip, Runnable onPress);
}
