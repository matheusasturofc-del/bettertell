package io.github.bettertell;

import io.github.bettertell.gui.Skins;
import io.github.bettertell.gui.WhisperScreen;
import io.github.bettertell.gui.WhisperToast;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

final class PlatformImpl implements Platform {
	@Override
	public String ownName() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null ? mc.player.getGameProfile().name() : null;
	}

	@Override
	public String onlineName(String name) {
		PlayerInfo info = Skins.online(name);
		return info != null ? info.getProfile().name() : null;
	}

	@Override
	public List<String> onlinePlayerNames() {
		List<String> names = new ArrayList<>();
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection != null) {
			for (PlayerInfo info : connection.getOnlinePlayers()) {
				names.add(info.getProfile().name());
			}
		}
		return names;
	}

	@Override
	public void sendCommand(String command) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection != null) {
			connection.sendCommand(command);
		}
	}

	@Override
	public boolean isViewing(String playerName) {
		return Minecraft.getInstance().gui.screen() instanceof WhisperScreen screen && screen.view().isShowing(playerName);
	}

	@Override
	public void showToast(String playerName, String text) {
		WhisperToast.show(Minecraft.getInstance().gui.toastManager(), playerName, text);
	}

	@Override
	public void playMessageSound() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.8f, 0.25f));
	}

	@Override
	public void openLink(String url) {
		try {
			ConfirmLinkScreen.confirmLinkNow(Minecraft.getInstance().gui.screen(), URI.create(url));
		} catch (IllegalArgumentException e) {
			BetterTellCore.LOGGER.debug("Not a link: {}", url);
		}
	}

	@Override
	public void copyToClipboard(String text) {
		Minecraft.getInstance().keyboardHandler.setClipboard(text);
	}
}
