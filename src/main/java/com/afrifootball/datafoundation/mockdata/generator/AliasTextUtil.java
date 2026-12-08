package com.afrifootball.datafoundation.mockdata.generator;

import java.text.Normalizer;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * Produces plausible alternate spellings / transliterations of a name by applying one of
 * a handful of common substitution patterns seen across African name transliterations
 * (e.g. "Mohamed" / "Mohammed", "Youssef" / "Yussuf"). These are heuristics for
 * generating realistic-looking test fixtures, not a linguistic authority.
 */
final class AliasTextUtil {

    private AliasTextUtil() {
    }

    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}");

    static String stripDiacritics(String input) {
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
        return DIACRITICS.matcher(decomposed).replaceAll("");
    }

    /** Applies the first matching rule; falls back to doubling a consonant. */
    static String alternateSpelling(String name, Random random) {
        if (name.contains("mm")) {
            return name.replaceFirst("mm", "m");
        }
        if (name.contains("Moham")) {
            return name.replaceFirst("Moham", "Mohamm");
        }
        if (name.contains("ou")) {
            return name.replaceFirst("ou", "u");
        }
        if (name.contains("Youssef")) {
            return name.replace("Youssef", "Yussuf");
        }
        if (name.contains("Yussuf")) {
            return name.replace("Yussuf", "Youssef");
        }
        if (name.contains("k")) {
            return name.replaceFirst("k", "c");
        }
        if (name.contains("ph")) {
            return name.replaceFirst("ph", "f");
        }
        String stripped = stripDiacritics(name);
        if (!stripped.equals(name)) {
            return stripped;
        }
        // Fallback: double the first vowel-adjacent consonant found after index 1.
        char[] chars = name.toCharArray();
        for (int i = 1; i < chars.length; i++) {
            if (Character.isLetter(chars[i]) && "aeiouAEIOU".indexOf(chars[i]) < 0) {
                StringBuilder sb = new StringBuilder(name);
                sb.insert(i, chars[i]);
                return sb.toString();
            }
        }
        return name + "-" + random.nextInt(99);
    }
}
