package io.github.bettertell.paper.ui;

import io.github.bettertell.paper.Conversation;
import org.bukkit.entity.Player;

/**
 * The window shown to players. paper/ui/dialog implements it with native dialogs (Minecraft 1.21.6+),
 * paper/ui/book with a written book for older versions. Both are named PlatformUi.
 */
public interface MessageUi {
	void openList(Player player);

	void openConversation(Player player, Conversation conversation);
}
