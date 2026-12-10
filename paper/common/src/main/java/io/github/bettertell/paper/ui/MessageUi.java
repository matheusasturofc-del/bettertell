package io.github.bettertell.paper.ui;

import io.github.bettertell.paper.Conversation;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The window shown to players. paper/ui/dialog implements it with native dialogs (Minecraft 1.21.6+),
 * paper/ui/book with a written book for older versions. Both are named PlatformUi.
 */
public interface MessageUi {
	void openList(Player player);

	void openConversation(Player player, Conversation conversation);

	/** Messages that contain the text, newest first; each opens its conversation. */
	void openSearch(Player player, String query);

	/** The players you blocked, to unblock them. */
	void openBlocked(Player player);

	/** Players the viewer can see on the server, without the viewer, sorted by name. */
	static List<Player> onlinePlayers(Player viewer) {
		List<Player> list = new ArrayList<>();
		for (Player online : Bukkit.getOnlinePlayers()) {
			if (!online.equals(viewer) && viewer.canSee(online)) {
				list.add(online);
			}
		}
		list.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
		return list;
	}
}
