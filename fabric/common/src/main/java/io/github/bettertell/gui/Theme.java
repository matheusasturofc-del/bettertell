package io.github.bettertell.gui;

import io.github.bettertell.BetterTellConfig;

import java.util.List;

/** The window's colours: the classic inventory grey, a dark one and a deep blue one. */
public record Theme(
	int panel, int panelLight, int panelShadow, int outline,
	int slot, int slotShadow, int slotLight, int label, int labelMuted,
	int log, int rowSelected, int rowSelectedOutline, int rowHover,
	int chip, int chipHover, int chipText,
	int field, int fieldBorder, int fieldBorderFocused, int fieldText, int fieldHint,
	int online, int offline, int empty) {

	public static final Theme LIGHT = new Theme(
		0xFFC6C6C6, 0xFFFFFFFF, 0xFF555555, 0xFF000000,
		0xFF8B8B8B, 0xFF373737, 0xFFFFFFFF, 0xFF404040, 0xFF6F6F6F,
		0xFF000000, 0xFF6B6B6B, 0xFFFFFFFF, 0x80FFFFFF,
		0xFF6B6B6B, 0xFF9A9A9A, 0xFFFFFFFF,
		0xFFFFFFFF, 0xFF8B8B8B, 0xFF373737, 0xFF404040, 0xFF8B8B8B,
		0xFF00AA00, 0xFF6F6F6F, 0xFFE0E0E0);

	public static final Theme DARK = new Theme(
		0xFF2D2D30, 0xFF4A4A4F, 0xFF141416, 0xFF000000,
		0xFF1C1C1E, 0xFF0A0A0A, 0xFF3C3C40, 0xFFE6E6E6, 0xFF9A9A9A,
		0xFF0E0E10, 0xFF3A3A3F, 0xFFBFBFBF, 0x40FFFFFF,
		0xFF3A3A3F, 0xFF55555B, 0xFFFFFFFF,
		0xFF141416, 0xFF5A5A5F, 0xFFDDDDDD, 0xFFF0F0F0, 0xFF8A8A8A,
		0xFF55FF55, 0xFF9A9A9A, 0xFF9A9A9A);

	public static final Theme OCEAN = new Theme(
		0xFF1B2A3A, 0xFF2E4A66, 0xFF0B141E, 0xFF000000,
		0xFF132131, 0xFF07101A, 0xFF2A4560, 0xFFDDEEFF, 0xFF8FA9C2,
		0xFF0A1622, 0xFF24405C, 0xFFA8D0F0, 0x40A8D0F0,
		0xFF24405C, 0xFF35597D, 0xFFFFFFFF,
		0xFF0E1C2A, 0xFF3D6080, 0xFFA8D0F0, 0xFFEAF4FF, 0xFF7F9AB5,
		0xFF55FF88, 0xFF8FA9C2, 0xFF8FA9C2);

	/** In the order the theme button goes through them. */
	public static final List<String> NAMES = List.of("light", "dark", "ocean");

	public static Theme current() {
		return switch (BetterTellConfig.get().theme) {
			case "dark" -> DARK;
			case "ocean" -> OCEAN;
			default -> LIGHT;
		};
	}

	public static String next(String name) {
		return NAMES.get((NAMES.indexOf(name) + 1) % NAMES.size());
	}

	/** The light theme draws text boxes white, so their text needs no shadow. */
	public boolean isLight() {
		return this == LIGHT;
	}
}
