package io.github.bettertell.chat;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Recognises private messages in plain chat text, for servers whose plugins (EssentialsX, CMI,
 * Hypixel-style networks...) send them as ordinary system messages instead of vanilla whispers.
 * Pure Java, so it can be tested without the game.
 */
public final class WhisperParser {
	private WhisperParser() {
	}

	/** Words servers use for "me" on either side of an arrow. */
	private static final Set<String> SELF_WORDS = Set.of("me", "you", "eu", "mim", "você", "voce", "tu", "tú", "ti", "yo", "mí", "moi", "ich", "mir");

	private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9A-FK-ORX]");
	private static final Pattern VALID_NAME = Pattern.compile("^[.*]?[A-Za-z0-9_]{1,16}$");
	private static final Pattern RANKS = Pattern.compile("[\\[(<{][^\\])>}]*[\\])>}]");

	private static final String ARROW = "(?:->|-->|→|➡|»|>>|⇒|=>)";

	/** Text inside the outer brackets, which may itself hold "[VIP]"-style ranks. */
	private static final String BRACKET_PART = "(?:\\[[^\\]]*\\]|[^\\]])+?";

	/** [Sender -> Receiver] message   (EssentialsX, CMI and most plugins) */
	private static final Pattern BRACKET_ARROW = Pattern.compile(
		"^\\[\\s*(?<from>" + BRACKET_PART + ")\\s*" + ARROW + "\\s*(?<to>" + BRACKET_PART + ")\\s*\\]\\s*:?\\s*(?<msg>.+)$");
	/** Sender -> Receiver: message */
	private static final Pattern PLAIN_ARROW = Pattern.compile(
		"^(?<from>[^:\\[\\]]{1,40}?)\\s*" + ARROW + "\\s*(?<to>[^:\\[\\]]{1,40}?)\\s*[:»>]\\s*(?<msg>.+)$");
	/** From Sender: message / De Sender: message */
	private static final Pattern FROM = Pattern.compile(
		"^(?i:from|de|von)\\s+(?<name>[^:]{1,48}?)\\s*[:»>]\\s*(?<msg>.+)$");
	/** To Receiver: message / Para Receiver: message */
	private static final Pattern TO = Pattern.compile(
		"^(?i:to|para|an)\\s+(?<name>[^:]{1,48}?)\\s*[:»>]\\s*(?<msg>.+)$");
	/** Vanilla English, Portuguese and Spanish wording, in case a server re-sends them as plain text. */
	private static final Pattern WHISPERS_TO_YOU = Pattern.compile(
		"^(?<name>.{1,48}?) (?i:whispers(?: to you)?|sussurra(?: para (?:você|voce|ti))?|te sussurra|te susurra|susurra)\\s*:\\s*(?<msg>.+)$");
	private static final Pattern YOU_WHISPER = Pattern.compile(
		"^(?i:you whisper to|você sussurra para|voce sussurra para|tu sussurras a|sussurraste a|le susurras a|susurras a) (?<name>.{1,48}?)\\s*:\\s*(?<msg>.+)$");

	public static Optional<Whisper> parse(String raw, String ownName) {
		if (raw == null) {
			return Optional.empty();
		}
		String text = FORMATTING.matcher(raw).replaceAll("").strip();
		if (text.isEmpty() || text.startsWith("<")) {
			// "<Player> hello" is public chat
			return Optional.empty();
		}

		Optional<Whisper> arrow = parseArrow(BRACKET_ARROW.matcher(text), ownName);
		if (arrow.isPresent()) {
			return arrow;
		}

		Matcher m = WHISPERS_TO_YOU.matcher(text);
		if (m.matches()) {
			return named(m.group("name"), m.group("msg"), false, ownName);
		}
		m = YOU_WHISPER.matcher(text);
		if (m.matches()) {
			return named(m.group("name"), m.group("msg"), true, ownName);
		}
		m = FROM.matcher(text);
		if (m.matches()) {
			return named(m.group("name"), m.group("msg"), false, ownName);
		}
		m = TO.matcher(text);
		if (m.matches()) {
			return named(m.group("name"), m.group("msg"), true, ownName);
		}
		return parseArrow(PLAIN_ARROW.matcher(text), ownName);
	}

	private static Optional<Whisper> parseArrow(Matcher m, String ownName) {
		if (!m.matches()) {
			return Optional.empty();
		}
		String from = m.group("from");
		String to = m.group("to");
		String msg = m.group("msg").strip();
		if (isSelf(to, ownName) && !isSelf(from, ownName)) {
			return cleanName(from).map(name -> new Whisper(name, msg, false));
		}
		if (isSelf(from, ownName) && !isSelf(to, ownName)) {
			return cleanName(to).map(name -> new Whisper(name, msg, true));
		}
		return Optional.empty();
	}

	private static Optional<Whisper> named(String rawName, String msg, boolean outgoing, String ownName) {
		if (isSelf(rawName, ownName)) {
			return Optional.empty();
		}
		return cleanName(rawName).map(name -> new Whisper(name, msg.strip(), outgoing));
	}

	private static boolean isSelf(String rawName, String ownName) {
		String stripped = RANKS.matcher(rawName).replaceAll("").strip().toLowerCase(Locale.ROOT);
		if (SELF_WORDS.contains(stripped)) {
			return true;
		}
		return ownName != null && cleanName(rawName).map(n -> n.equalsIgnoreCase(ownName)).orElse(false);
	}

	/** "[VIP] ✦ Steve" becomes "Steve". Gives nothing when what is left is not a single player name. */
	static Optional<String> cleanName(String rawName) {
		String stripped = RANKS.matcher(rawName).replaceAll(" ").strip();
		if (stripped.isEmpty()) {
			return Optional.empty();
		}
		// Drop decoration such as "✦" or "~", then exactly one word must remain:
		// this keeps sentences like "To claim your reward: click here" from passing as messages.
		String name = null;
		for (String part : stripped.split("\\s+")) {
			String cleaned = part.replaceAll("[^A-Za-z0-9_.*]", "");
			if (cleaned.replaceAll("[.*]", "").isEmpty()) {
				continue;
			}
			if (name != null) {
				return Optional.empty();
			}
			name = cleaned;
		}
		return name != null && VALID_NAME.matcher(name).matches() ? Optional.of(name) : Optional.empty();
	}
}
