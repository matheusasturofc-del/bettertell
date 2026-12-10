package io.github.bettertell.gui;

import io.github.bettertell.Lang;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Locale;

/** Advancement-style toast: player's face, "Steve whispers" and the start of the message. */
public final class WhisperToast implements Toast {
	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("toast/advancement");
	private static final long DISPLAY_TIME_MS = 5000;

	private final String playerName;
	private String text;
	private int count = 1;
	private boolean restart = true;
	private long shownSince;
	private Visibility visibility = Visibility.SHOW;

	public WhisperToast(String playerName, String text) {
		this.playerName = playerName;
		this.text = text;
	}

	/** Shows a toast, or refreshes the one already on screen for the same player. */
	public static void show(ToastManager manager, String playerName, String text) {
		WhisperToast existing = manager.getToast(WhisperToast.class, playerName.toLowerCase(Locale.ROOT));
		if (existing != null) {
			existing.text = text;
			existing.count++;
			existing.restart = true;
		} else {
			manager.addToast(new WhisperToast(playerName, text));
		}
	}

	@Override
	public Object getToken() {
		return playerName.toLowerCase(Locale.ROOT);
	}

	@Override
	public Visibility getWantedVisibility() {
		return visibility;
	}

	@Override
	public void update(ToastManager manager, long time) {
		if (restart) {
			shownSince = time;
			restart = false;
		}
		visibility = time - shownSince >= DISPLAY_TIME_MS * manager.getNotificationDisplayTimeMultiplier()
			? Visibility.HIDE : Visibility.SHOW;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, Font font, long time) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND, 0, 0, width(), height());
		PlayerFaceExtractor.extractRenderState(g, Skins.of(playerName), 8, 8, 16);

		Component title = count > 1
			? Lang.tr("bettertell.toast.title.many", playerName, count)
			: Lang.tr("bettertell.toast.title", playerName);
		g.text(font, title, 30, 7, 0xFFFFFF55, false);

		int maxWidth = width() - 30 - 6;
		String line = text;
		if (font.width(line) > maxWidth) {
			line = font.plainSubstrByWidth(line, maxWidth - font.width("...")) + "...";
		}
		g.text(font, line, 30, 18, 0xFFFFFFFF, false);
	}
}
