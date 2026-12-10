package io.github.bettertell.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.UUIDUtil;
import net.minecraft.client.resources.PlayerSkin;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Finds a player's skin by name, remembering it after they log off. */
public final class Skins {
	private static final Map<String, PlayerSkin> LAST_SEEN = new HashMap<>();

	private Skins() {
	}

	public static PlayerInfo online(String name) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection == null) {
			return null;
		}
		for (PlayerInfo info : connection.getOnlinePlayers()) {
			if (info.getProfile().getName().equalsIgnoreCase(name)) {
				return info;
			}
		}
		return null;
	}

	public static PlayerSkin of(String name) {
		String key = name.toLowerCase(Locale.ROOT);
		PlayerInfo info = online(name);
		if (info != null) {
			PlayerSkin skin = info.getSkin();
			LAST_SEEN.put(key, skin);
			return skin;
		}
		PlayerSkin remembered = LAST_SEEN.get(key);
		return remembered != null ? remembered : DefaultPlayerSkin.get(UUIDUtil.createOfflinePlayerUUID(name));
	}
}
