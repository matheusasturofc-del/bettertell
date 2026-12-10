package io.github.bettertell.gui;

import io.github.bettertell.BetterTellConfig;

import java.util.List;

/** Colours for your own message bubbles. */
public record BubbleColor(String name, int fill, int border, int label) {
	public static final List<BubbleColor> ALL = List.of(
		new BubbleColor("green", 0xFF1D3B1D, 0xFF3F7F3F, 0xFF55FF55),
		new BubbleColor("blue", 0xFF1A2A4A, 0xFF3A5FA8, 0xFF6FA8FF),
		new BubbleColor("purple", 0xFF33204A, 0xFF7048A8, 0xFFC08CFF),
		new BubbleColor("orange", 0xFF4A2C12, 0xFFA8622A, 0xFFFFAA55),
		new BubbleColor("pink", 0xFF4A1E36, 0xFFA8467A, 0xFFFF88C8),
		new BubbleColor("cyan", 0xFF12383E, 0xFF2A8A96, 0xFF55FFFF),
		new BubbleColor("red", 0xFF4A1616, 0xFFA83A3A, 0xFFFF6B6B),
		new BubbleColor("gold", 0xFF453A10, 0xFFA88A28, 0xFFFFD84A));

	public static final List<String> NAMES = ALL.stream().map(BubbleColor::name).toList();

	public static BubbleColor current() {
		String name = BetterTellConfig.get().bubbleColor;
		for (BubbleColor color : ALL) {
			if (color.name.equals(name)) {
				return color;
			}
		}
		return ALL.get(0);
	}

	public static String next(String name) {
		return NAMES.get((Math.max(0, NAMES.indexOf(name)) + 1) % NAMES.size());
	}
}
