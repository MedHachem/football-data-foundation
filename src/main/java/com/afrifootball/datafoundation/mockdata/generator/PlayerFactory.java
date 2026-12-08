package com.afrifootball.datafoundation.mockdata.generator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.Alias;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.GenPlayer;
import com.afrifootball.datafoundation.mockdata.generator.ReferenceCatalog.CountryRef;
import com.afrifootball.datafoundation.mockdata.generator.ReferenceCatalog.PositionRef;

/**
 * Builds the 300 fictional players, including the deliberate edge cases requested for the
 * mock dataset: similar/colliding names, incomplete histories and alternate-spelling
 * aliases. See the class-level note on {@link NamePools} - none of this is a real
 * footballer's identity.
 */
final class PlayerFactory {

    static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    private static final int PLAYER_COUNT = 300;
    private static final int INCOMPLETE_HISTORY_COUNT = 15;
    private static final int LEGITIMATE_NAME_COLLISION_PAIRS = 6;
    private static final int DUPLICATE_SUSPECT_PAIRS = 4;
    private static final int ALIAS_COUNT = 30;

    private PlayerFactory() {
    }

    static List<GenPlayer> generatePlayers(Random random) {
        List<GenPlayer> players = new ArrayList<>(PLAYER_COUNT);
        List<CountryRef> countries = ReferenceCatalog.COUNTRIES;

        for (int i = 0; i < PLAYER_COUNT; i++) {
            CountryRef country = countries.get(i % countries.size());
            players.add(generateBasePlayer(i, country, random));
        }

        applyNameCollisionEdgeCases(players, random);
        applyIncompleteHistoryEdgeCases(players, random);
        return players;
    }

    static List<Alias> generateAliases(List<GenPlayer> players, Random random) {
        List<Alias> aliases = new ArrayList<>();
        List<Integer> chosen = pickDistinctIndices(random, players.size(), ALIAS_COUNT);

        for (int idx : chosen) {
            GenPlayer p = players.get(idx);
            Alias alias = new Alias();
            alias.playerCode = p.code;
            alias.isPrimary = false;

            double r = random.nextDouble();
            if (r < 0.35) {
                alias.aliasType = "NICKNAME";
                alias.aliasName = RandomUtil.pick(random, NamePools.NICKNAMES);
            } else if (r < 0.70) {
                alias.aliasType = "ALTERNATE_SPELLING";
                boolean tweakLast = random.nextBoolean();
                alias.aliasName = tweakLast
                        ? p.firstName + " " + AliasTextUtil.alternateSpelling(p.lastName, random)
                        : AliasTextUtil.alternateSpelling(p.firstName, random) + " " + p.lastName;
            } else if (r < 0.90) {
                alias.aliasType = "TRANSLITERATION";
                String fullName = p.firstName + " " + p.lastName;
                String stripped = AliasTextUtil.stripDiacritics(fullName);
                alias.aliasName = stripped.equals(fullName)
                        ? AliasTextUtil.alternateSpelling(p.firstName, random) + " " + p.lastName
                        : stripped;
            } else {
                alias.aliasType = "MISSPELLING";
                alias.aliasName = AliasTextUtil.alternateSpelling(p.firstName, random) + " "
                        + AliasTextUtil.alternateSpelling(p.lastName, random);
            }
            aliases.add(alias);
        }
        return aliases;
    }

    private static GenPlayer generateBasePlayer(int index, CountryRef country, Random random) {
        GenPlayer p = new GenPlayer();
        p.code = String.format("P%04d", index + 1);
        p.firstName = RandomUtil.pick(random, NamePools.FIRST_NAMES.get(country.iso3()));
        p.lastName = RandomUtil.pick(random, NamePools.LAST_NAMES.get(country.iso3()));
        p.displayName = RandomUtil.chance(random, 0.10) ? p.firstName : p.firstName + " " + p.lastName;
        p.nationalityIso3 = country.iso3();

        if (RandomUtil.chance(random, 0.08)) {
            CountryRef secondary;
            do {
                secondary = RandomUtil.pick(random, ReferenceCatalog.COUNTRIES);
            } while (secondary.iso3().equals(country.iso3()));
            p.secondaryNationalityIso3 = secondary.iso3();
        }

        PositionRef position = RandomUtil.weightedPick(random, ReferenceCatalog.POSITIONS, PositionRef::weight);
        p.positionCode = position.code();
        p.positionCategory = position.category();

        int age = RandomUtil.clamp((int) Math.round(24 + random.nextGaussian() * 5), 17, 38);
        p.dob = TODAY.minusYears(age).minusDays(random.nextInt(365));
        p.dobConfidence = "EXACT";
        p.retired = age >= 35 && RandomUtil.chance(random, 0.55);

        boolean tall = "GOALKEEPER".equals(position.category()) || "CB".equals(position.code());
        p.heightCm = tall ? RandomUtil.between(random, 180, 200) : RandomUtil.between(random, 165, 190);

        p.verificationStatus = RandomUtil.verificationStatus(random);
        p.nationalTeamRegular = RandomUtil.chance(random, 0.25);

        return p;
    }

    private static void applyNameCollisionEdgeCases(List<GenPlayer> players, Random random) {
        List<Integer> used = new ArrayList<>();

        for (int pair = 0; pair < LEGITIMATE_NAME_COLLISION_PAIRS; pair++) {
            GenPlayer source = players.get(pickUnused(random, players.size(), used));
            GenPlayer target = players.get(pickUnused(random, players.size(), used));
            // Two distinct individuals who happen to share a first+last name. Nationality,
            // DOB and position are deliberately left untouched: similarity-by-name alone
            // must not be enough for PlayerSimilarityService to call these a duplicate.
            target.firstName = source.firstName;
            target.lastName = source.lastName;
            target.displayName = source.firstName + " " + source.lastName;
        }

        for (int pair = 0; pair < DUPLICATE_SUSPECT_PAIRS; pair++) {
            GenPlayer source = players.get(pickUnused(random, players.size(), used));
            GenPlayer target = players.get(pickUnused(random, players.size(), used));
            // Same person, entered twice with a spelling slip: same nationality, DOB
            // within a month, near-identical name. This is the scenario
            // player_duplicate_flag and PlayerSimilarityService exist to catch.
            target.nationalityIso3 = source.nationalityIso3;
            target.positionCode = source.positionCode;
            target.positionCategory = source.positionCategory;
            target.dob = source.dob != null ? source.dob.plusDays(random.nextInt(60) - 30) : null;
            if (random.nextBoolean()) {
                target.lastName = AliasTextUtil.alternateSpelling(source.lastName, random);
                target.firstName = source.firstName;
            } else {
                target.firstName = AliasTextUtil.alternateSpelling(source.firstName, random);
                target.lastName = source.lastName;
            }
            target.displayName = target.firstName + " " + target.lastName;
        }
    }

    private static void applyIncompleteHistoryEdgeCases(List<GenPlayer> players, Random random) {
        for (int idx : pickDistinctIndices(random, players.size(), INCOMPLETE_HISTORY_COUNT)) {
            GenPlayer p = players.get(idx);
            p.incompleteHistory = true;
            if (RandomUtil.chance(random, 0.6)) {
                p.dob = null;
                p.dobConfidence = "UNKNOWN";
            } else {
                p.dobConfidence = "YEAR_ONLY";
            }
            if (RandomUtil.chance(random, 0.3)) {
                p.positionCode = null;
                p.positionCategory = null;
            }
        }
    }

    private static int pickUnused(Random random, int size, List<Integer> used) {
        int idx;
        do {
            idx = random.nextInt(size);
        } while (used.contains(idx));
        used.add(idx);
        return idx;
    }

    private static List<Integer> pickDistinctIndices(Random random, int size, int count) {
        List<Integer> chosen = new ArrayList<>();
        while (chosen.size() < count) {
            int idx = random.nextInt(size);
            if (!chosen.contains(idx)) {
                chosen.add(idx);
            }
        }
        return chosen;
    }
}
