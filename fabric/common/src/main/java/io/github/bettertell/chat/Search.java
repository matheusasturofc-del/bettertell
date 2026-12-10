package io.github.bettertell.chat;

import java.text.Normalizer;
import java.util.Locale;

/** Text search that ignores case and accents, so "nao" finds "Não". */
public final class Search {
	private Search() {
	}

	public static String fold(String text) {
		String lower = text.toLowerCase(Locale.ROOT);
		return Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
	}

	public static boolean contains(String text, String query) {
		if (query == null || query.isBlank()) {
			return true;
		}
		return text != null && fold(text).contains(fold(query.strip()));
	}
}
