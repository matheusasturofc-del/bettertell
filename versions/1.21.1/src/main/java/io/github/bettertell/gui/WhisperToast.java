package io.github.bettertell.gui;

import io.github.bettertell.Lang;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

/** Advancement-style toast: player's face, "Steve whispers" and the start of the message. */
public final class WhisperToast implements Toast {
	private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("toast/advancement");
	private static final long DISPLAY_TIME_MS = 5000;

	private final String playerName;
	private String text;
	private int count = 1;
	private boolean restart = true;
	private long shownSince;

	public WhisperToast(String playerName, String text) {
		this.playerName = playerName;
		this.text = text;
	}

	/** Shows a toast, or refreshes the one already on screen for the same player. */
	public static void show(ToastComponent toasts, String playerName, String text) {
		WhisperToast existing = toasts.getToast(WhisperToast.class, playerName.toLowerCase(Locale.ROOT));
		if (existing != null) {
			existing.text = text;
			existing.count++;
			existing.restart = true;
		} else {
			toasts.addToast(new WhisperToast(playerName, text));
		}
	}

	@Override
	public Object getToken() {
		return playerName.toLowerCase(Locale.ROOT);
	}

	@Override
	public Visibility render(GuiGraphics g, ToastComponent toasts, long time) {
		if (restart) {
			shownSince = time;
			restart = false;
		}
		Font font = toasts.getMinecraft().font;
		g.blitSprite(BACKGROUND, 0, 0, width(), height());
		PlayerFaceRenderer.draw(g, Skins.of(playerName), 8, 8, 16);

		Component title = count > 1
			? Lang.tr("bettertell.toast.title.many", playerName, count)
			: Lang.tr("bettertell.toast.title", playerName);
		g.drawString(font, title, 30, 7, 0xFFFFFF55, false);

		int maxWidth = width() - 30 - 6;
		String line = text;
		if (font.width(line) > maxWidth) {
			line = font.plainSubstrByWidth(line, maxWidth - font.width("...")) + "...";
		}
		g.drawString(font, line, 30, 18, 0xFFFFFFFF, false);

		return time - shownSince >= DISPLAY_TIME_MS * toasts.getNotificationDisplayTimeMultiplier()
			? Visibility.HIDE : Visibility.SHOW;
	}
}
