package com.afrifootball.datafoundation.util;

import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * Mirrors the database's {@code normalized_name} generated column (V1's
 * {@code f_unaccent_immutable} + {@code lower()}): diacritic-stripped, lowercased. Used to
 * build search patterns that actually match what's stored, so e.g. searching "traore"
 * finds a player stored as "Traoré".
 */
public final class NameNormalizer {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}");

    private NameNormalizer() {
    }

    public static String normalize(String input) {
        if (input == null) {
            return null;
        }
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
        return DIACRITICS.matcher(decomposed).replaceAll("").toLowerCase();
    }
}
