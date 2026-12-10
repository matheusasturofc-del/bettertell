package io.github.bettertell;

import java.util.List;

/**
 * What the shared code needs from the game, implemented once per Minecraft version
 * (versions/&lt;mc&gt;/.../PlatformImpl). Everything else lives in common/.
 */
public interface Platform {
	/** Our own player name, or null when not in a world. */
	String ownName();

	/** The player's name as the server spells it when they are online, otherwise null. */
	String onlineName(String name);

	/** Names of every player in the tab list. */
	List<String> onlinePlayerNames();

	/** Sends a command to the server, without the leading slash. Does nothing when not connected. */
	void sendCommand(String command);

	/** True when the message window is open on the conversation with that player. */
	boolean isViewing(String playerName);

	void showToast(String playerName, String text);

	void playMessageSound();

	/** Asks before opening a link in the browser, like links in the chat. */
	void openLink(String url);

	void copyToClipboard(String text);

	static Platform get() {
		return Holder.instance;
	}

	static void set(Platform platform) {
		Holder.instance = platform;
	}

	final class Holder {
		private static Platform instance;

		private Holder() {
		}
	}
}
