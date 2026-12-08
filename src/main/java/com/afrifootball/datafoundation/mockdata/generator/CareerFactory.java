package com.afrifootball.datafoundation.mockdata.generator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.ClubSpell;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.GenPlayer;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.MatchRow;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.Participation;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.Trophy;
import com.afrifootball.datafoundation.mockdata.generator.ReferenceCatalog.ClubRef;
import com.afrifootball.datafoundation.mockdata.generator.ReferenceCatalog.SeasonRef;

/**
 * Builds club history, competition participation, trophies and a handful of scaffold
 * matches for the generated players, at season granularity: each player is assigned at
 * most one club per season, and consecutive seasons at the same club are collapsed into a
 * single {@code player_club_history} row. This keeps the generated spells trivially
 * non-overlapping (the one deliberate exception being the occasional extra LOAN row,
 * which is allowed to overlap by design - see V11's exclusion constraint).
 */
final class CareerFactory {

    private static final List<SeasonRef> SEASONS = ReferenceCatalog.SEASONS;
    private static final int NUM_SEASONS = SEASONS.size();

    private static final Map<String, ClubRef> CLUBS_BY_CODE = ReferenceCatalog.CLUBS.stream()
            .collect(Collectors.toMap(ClubRef::code, c -> c));

    private static final Map<String, String> DOMESTIC_LEAGUE_BY_COUNTRY = Map.of(
            "EGY", "EGY-PL",
            "MAR", "MAR-BOT",
            "NGA", "NGA-NPFL",
            "ZAF", "ZAF-PSL",
            "GHA", "GHA-PL"
    );

    private static final int MAX_TROPHY_EDITIONS = 18;
    private static final int MAX_INDIVIDUAL_AWARDS = 16;

    static final class CareerResult {
        final List<ClubSpell> clubHistory = new ArrayList<>();
        final List<Participation> participations = new ArrayList<>();
        final List<Trophy> trophies = new ArrayList<>();
        final List<MatchRow> matches = new ArrayList<>();
    }

    private CareerFactory() {
    }

    static CareerResult generate(List<GenPlayer> players, Random random) {
        CareerResult result = new CareerResult();
        Map<String, String[]> seasonClubByPlayer = new HashMap<>();

        for (GenPlayer p : players) {
            String[] seasonClub = new String[NUM_SEASONS];
            if (p.incompleteHistory) {
                handleIncompleteHistory(p, result, random);
            } else {
                assignSeasonClubs(p, seasonClub, random);
                emitClubHistoryRows(p, seasonClub, result, random);
                maybeAddLoanRow(p, seasonClub, result, random);
            }
            seasonClubByPlayer.put(p.code, seasonClub);
        }

        Map<String, String> continentalQualification = buildContinentalQualification(random);
        generateParticipations(players, seasonClubByPlayer, continentalQualification, result, random);
        generateTrophies(result, random);
        generateMatches(result, random);

        return result;
    }

    // ---- club history -------------------------------------------------

    private static void handleIncompleteHistory(GenPlayer p, CareerResult result, Random random) {
        if (RandomUtil.chance(random, 0.5)) {
            return; // genuinely no club history on record at all
        }
        ClubRef club = RandomUtil.pick(random, ReferenceCatalog.CLUBS);
        ClubSpell spell = new ClubSpell();
        spell.playerCode = p.code;
        spell.clubCode = club.code();
        spell.startConfidence = "UNKNOWN";
        spell.endConfidence = "UNKNOWN";
        spell.transferType = "UNKNOWN";
        spell.current = false;
        spell.verificationStatus = "UNVERIFIED";
        result.clubHistory.add(spell);
    }

    private static void assignSeasonClubs(GenPlayer p, String[] seasonClub, Random random) {
        int careerStartIdx = computeCareerStartIdx(p);
        int careerEndIdx = p.retired
                ? RandomUtil.clamp(RandomUtil.between(random, careerStartIdx, NUM_SEASONS - 2), 0, NUM_SEASONS - 1)
                : NUM_SEASONS - 1;
        if (careerStartIdx > careerEndIdx) {
            careerStartIdx = careerEndIdx;
        }
        p.activeFromSeasonIdx = careerStartIdx;
        p.activeToSeasonIdx = careerEndIdx;

        String currentClub = null;
        for (int i = careerStartIdx; i <= careerEndIdx; i++) {
            double domesticProbability = Math.max(0.3, 0.85 - 0.12 * (i - careerStartIdx));
            if (currentClub == null || RandomUtil.chance(random, 0.38)) {
                currentClub = pickClub(p, domesticProbability, random, currentClub);
            }
            seasonClub[i] = currentClub;
        }
    }

    private static int computeCareerStartIdx(GenPlayer p) {
        if (p.dob == null) {
            return 0;
        }
        int debutYear = p.dob.getYear() + 18;
        for (int i = 0; i < NUM_SEASONS; i++) {
            if (SEASONS.get(i).start().getYear() >= debutYear) {
                return i;
            }
        }
        return NUM_SEASONS - 1;
    }

    private static String pickClub(GenPlayer p, double domesticProbability, Random random, String excludeCode) {
        List<ClubRef> pool = RandomUtil.chance(random, domesticProbability)
                ? ReferenceCatalog.CLUBS.stream().filter(c -> c.countryIso3().equals(p.nationalityIso3)).toList()
                : ReferenceCatalog.CLUBS;
        List<ClubRef> candidates = excludeCode == null
                ? pool
                : pool.stream().filter(c -> !c.code().equals(excludeCode)).toList();
        if (candidates.isEmpty()) {
            candidates = ReferenceCatalog.CLUBS.stream().filter(c -> !c.code().equals(excludeCode)).toList();
        }
        return RandomUtil.pick(random, candidates).code();
    }

    private static void emitClubHistoryRows(GenPlayer p, String[] seasonClub, CareerResult result, Random random) {
        int i = p.activeFromSeasonIdx;
        boolean firstSpellEver = true;
        while (i <= p.activeToSeasonIdx) {
            String club = seasonClub[i];
            int runStart = i;
            while (i + 1 <= p.activeToSeasonIdx && club.equals(seasonClub[i + 1])) {
                i++;
            }
            int runEnd = i;
            boolean isLastRun = runEnd == p.activeToSeasonIdx;

            ClubSpell spell = new ClubSpell();
            spell.playerCode = p.code;
            spell.clubCode = club;
            spell.seasonName = SEASONS.get(runStart).name();
            spell.start = SEASONS.get(runStart).start();
            spell.end = (isLastRun && !p.retired) ? null : SEASONS.get(runEnd).end();
            spell.startConfidence = "EXACT";
            spell.endConfidence = spell.end == null ? "ONGOING" : "EXACT";
            spell.transferType = firstSpellEver ? firstSpellTransferType(p, runStart, random) : pickTransferType(random);
            firstSpellEver = false;
            spell.shirtNumber = RandomUtil.between(random, 1, 34);
            applyStats(p, runEnd - runStart + 1, spell, random);
            spell.current = isLastRun && !p.retired;
            spell.verificationStatus = RandomUtil.verificationStatus(random);
            result.clubHistory.add(spell);

            i = runEnd + 1;
        }
    }

    private static String firstSpellTransferType(GenPlayer p, int seasonIdx, Random random) {
        int ageAtStart = p.dob == null ? 20 : SEASONS.get(seasonIdx).start().getYear() - p.dob.getYear();
        return ageAtStart <= 19 ? "YOUTH" : pickTransferType(random);
    }

    private static String pickTransferType(Random random) {
        double r = random.nextDouble();
        if (r < 0.65) {
            return "TRANSFER";
        } else if (r < 0.80) {
            return "LOAN";
        } else if (r < 0.95) {
            return "FREE_AGENT";
        } else {
            return "UNKNOWN";
        }
    }

    private static void maybeAddLoanRow(GenPlayer p, String[] seasonClub, CareerResult result, Random random) {
        if (!RandomUtil.chance(random, 0.15)) {
            return;
        }
        List<Integer> activeSeasons = new ArrayList<>();
        for (int i = 0; i < NUM_SEASONS; i++) {
            if (seasonClub[i] != null) {
                activeSeasons.add(i);
            }
        }
        if (activeSeasons.isEmpty()) {
            return;
        }
        int seasonIdx = RandomUtil.pick(random, activeSeasons);
        String primaryClub = seasonClub[seasonIdx];
        String loanClubCode = pickClub(p, 0.0, random, primaryClub);
        if (loanClubCode.equals(primaryClub)) {
            return;
        }
        ClubRef loanClub = CLUBS_BY_CODE.get(loanClubCode);
        SeasonRef season = SEASONS.get(seasonIdx);

        ClubSpell loan = new ClubSpell();
        loan.playerCode = p.code;
        loan.clubCode = loanClub.code();
        loan.seasonName = season.name();
        loan.start = season.start();
        loan.end = season.start().plusMonths(5);
        loan.startConfidence = "EXACT";
        loan.endConfidence = "EXACT";
        loan.transferType = "LOAN";
        loan.shirtNumber = RandomUtil.between(random, 1, 40);
        applyStats(p, 1, loan, random);
        loan.appearances = loan.appearances == null ? null : Math.max(1, loan.appearances / 2);
        loan.current = false;
        loan.verificationStatus = RandomUtil.verificationStatus(random);
        result.clubHistory.add(loan);
    }

    private static void applyStats(GenPlayer p, int seasonsSpanned, ClubSpell spell, Random random) {
        int perSeasonApps = RandomUtil.between(random, 12, 34);
        spell.appearances = perSeasonApps * seasonsSpanned;

        int goalCap;
        int assistCap;
        String category = p.positionCategory == null ? "MIDFIELDER" : p.positionCategory;
        switch (category) {
            case "GOALKEEPER" -> {
                goalCap = 0;
                assistCap = 1;
            }
            case "DEFENDER" -> {
                goalCap = 3;
                assistCap = 3;
            }
            case "FORWARD" -> {
                goalCap = 15;
                assistCap = 6;
            }
            default -> {
                goalCap = 6;
                assistCap = 8;
            }
        }
        spell.goals = (goalCap == 0 ? 0 : RandomUtil.between(random, 0, goalCap)) * seasonsSpanned;
        spell.assists = RandomUtil.between(random, 0, assistCap) * seasonsSpanned;
    }

    // ---- competition participation -------------------------------------

    private static Map<String, String> buildContinentalQualification(Random random) {
        Map<String, String> qualification = new HashMap<>();
        for (ClubRef club : ReferenceCatalog.CLUBS) {
            for (int s = 0; s < NUM_SEASONS; s++) {
                double r = random.nextDouble();
                String comp = r < 0.06 ? "CAF-CL" : (r < 0.12 ? "CAF-CC" : null);
                if (comp != null) {
                    qualification.put(club.code() + "|" + s, comp);
                }
            }
        }
        return qualification;
    }

    private static void generateParticipations(List<GenPlayer> players, Map<String, String[]> seasonClubByPlayer,
                                                 Map<String, String> continentalQualification, CareerResult result,
                                                 Random random) {
        for (GenPlayer p : players) {
            String[] seasonClub = seasonClubByPlayer.get(p.code);
            for (int i = 0; i < NUM_SEASONS; i++) {
                String club = seasonClub[i];
                if (club == null || !RandomUtil.chance(random, 0.55)) {
                    continue;
                }
                ClubRef clubRef = CLUBS_BY_CODE.get(club);
                String domesticComp = DOMESTIC_LEAGUE_BY_COUNTRY.get(clubRef.countryIso3());
                if (domesticComp != null) {
                    result.participations.add(buildClubParticipation(p, domesticComp, i, club, random));
                }
                String continentalComp = continentalQualification.get(club + "|" + i);
                if (continentalComp != null) {
                    result.participations.add(buildClubParticipation(p, continentalComp, i, club, random));
                }
            }
            if (p.nationalTeamRegular) {
                for (String afconSeason : ReferenceCatalog.AFCON_SEASONS) {
                    int seasonIdx = seasonIndexOf(afconSeason);
                    if (seasonIdx < p.activeFromSeasonIdx || seasonIdx > p.activeToSeasonIdx
                            || !RandomUtil.chance(random, 0.7)) {
                        continue;
                    }
                    result.participations.add(buildCountryParticipation(p, afconSeason, random));
                }
            }
        }
    }

    private static int seasonIndexOf(String seasonName) {
        for (int i = 0; i < SEASONS.size(); i++) {
            if (SEASONS.get(i).name().equals(seasonName)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unknown season: " + seasonName);
    }

    private static Participation buildClubParticipation(GenPlayer p, String competitionCode, int seasonIdx,
                                                          String clubCode, Random random) {
        Participation participation = new Participation();
        participation.playerCode = p.code;
        participation.competitionCode = competitionCode;
        participation.seasonName = SEASONS.get(seasonIdx).name();
        participation.side = "CLUB";
        participation.clubCode = clubCode;
        participation.appearances = RandomUtil.between(random, 5, 34);
        boolean forward = "FORWARD".equals(p.positionCategory);
        participation.goals = RandomUtil.between(random, 0, forward ? 18 : 6);
        participation.assists = RandomUtil.between(random, 0, 8);
        participation.minutesPlayed = participation.appearances * RandomUtil.between(random, 55, 90);
        participation.verificationStatus = RandomUtil.verificationStatus(random);
        return participation;
    }

    private static Participation buildCountryParticipation(GenPlayer p, String seasonName, Random random) {
        Participation participation = new Participation();
        participation.playerCode = p.code;
        participation.competitionCode = "AFCON";
        participation.seasonName = seasonName;
        participation.side = "COUNTRY";
        participation.countryIso3 = p.nationalityIso3;
        participation.appearances = RandomUtil.between(random, 1, 7);
        boolean forward = "FORWARD".equals(p.positionCategory);
        participation.goals = RandomUtil.between(random, 0, forward ? 5 : 2);
        participation.assists = RandomUtil.between(random, 0, 3);
        participation.minutesPlayed = participation.appearances * RandomUtil.between(random, 45, 90);
        participation.verificationStatus = RandomUtil.verificationStatus(random);
        return participation;
    }

    // ---- trophies --------------------------------------------------------

    private static void generateTrophies(CareerResult result, Random random) {
        Map<String, List<Participation>> byEdition = result.participations.stream()
                .collect(Collectors.groupingBy(pcp -> pcp.competitionCode + "|" + pcp.seasonName));

        List<String> editionKeys = new ArrayList<>(byEdition.keySet());
        Collections.shuffle(editionKeys, random);
        int editionsToAward = Math.min(editionKeys.size(), MAX_TROPHY_EDITIONS);

        for (int e = 0; e < editionsToAward; e++) {
            String key = editionKeys.get(e);
            String[] parts = key.split("\\|", 2);
            String competitionCode = parts[0];
            String seasonName = parts[1];
            List<Participation> participants = byEdition.get(key);

            Map<String, List<Participation>> bySide = participants.stream()
                    .collect(Collectors.groupingBy(pcp -> pcp.clubCode != null ? "C:" + pcp.clubCode : "N:" + pcp.countryIso3));
            List<String> sideKeys = new ArrayList<>(bySide.keySet());
            if (sideKeys.isEmpty()) {
                continue;
            }
            String winnerSide = RandomUtil.pick(random, sideKeys);
            List<Participation> roster = new ArrayList<>(bySide.get(winnerSide));
            Collections.shuffle(roster, random);
            int rosterCap = Math.min(roster.size(), RandomUtil.between(random, 2, 6));

            for (int r = 0; r < rosterCap; r++) {
                Participation participant = roster.get(r);
                Trophy trophy = new Trophy();
                trophy.playerCode = participant.playerCode;
                trophy.competitionCode = competitionCode;
                trophy.seasonName = seasonName;
                trophy.trophyType = "TEAM_COMPETITION";
                trophy.clubCode = participant.clubCode;
                trophy.countryIso3 = participant.countryIso3;
                trophy.awardedDate = seasonEndOf(seasonName);
                trophy.verificationStatus = RandomUtil.verificationStatus(random);
                result.trophies.add(trophy);
            }
        }

        addIndividualAwards(result, random);
    }

    private static void addIndividualAwards(CareerResult result, Random random) {
        List<String> awardNames = List.of("Golden Boot", "Best Player", "Best Young Player", "Best Goalkeeper");
        List<Participation> pool = new ArrayList<>(result.participations);
        Collections.shuffle(pool, random);
        int count = Math.min(pool.size(), MAX_INDIVIDUAL_AWARDS);

        for (int i = 0; i < count; i++) {
            Participation participant = pool.get(i);
            Trophy trophy = new Trophy();
            trophy.playerCode = participant.playerCode;
            trophy.competitionCode = participant.competitionCode;
            trophy.seasonName = participant.seasonName;
            trophy.trophyType = "INDIVIDUAL_AWARD";
            trophy.awardName = RandomUtil.pick(random, awardNames);
            trophy.awardedDate = seasonEndOf(participant.seasonName);
            trophy.verificationStatus = RandomUtil.verificationStatus(random);
            result.trophies.add(trophy);
        }
    }

    private static LocalDate seasonEndOf(String seasonName) {
        return SEASONS.get(seasonIndexOf(seasonName)).end();
    }

    // ---- matches (scaffold only, see V14 comment) -------------------------

    private static void generateMatches(CareerResult result, Random random) {
        addMatch(result, "EGY-PL", "2024/2025", "EGY-AHL", "EGY-ZAM",
                LocalDate.of(2025, 3, 14), "Matchday 20", "Cairo International Stadium", 2, 1, "PLAYED", random);
        addMatch(result, "EGY-PL", "2024/2025", "EGY-MAS", "EGY-AHL",
                LocalDate.of(2025, 4, 2), "Matchday 23", "Port Said Stadium", 0, 3, "PLAYED", random);
        addMatch(result, "MAR-BOT", "2024/2025", "MAR-RAJ", "MAR-WYD",
                LocalDate.of(2025, 2, 21), "Casablanca Derby", "Mohammed V Stadium", 1, 1, "PLAYED", random);
        addMatch(result, "NGA-NPFL", "2024/2025", "NGA-ENY", "NGA-KAN",
                LocalDate.of(2025, 1, 18), "Matchday 15", "Enyimba International Stadium", 2, 0, "PLAYED", random);
        addMatch(result, "ZAF-PSL", "2024/2025", "ZAF-CHI", "ZAF-PIR",
                LocalDate.of(2025, 3, 1), "Soweto Derby", "FNB Stadium", 1, 1, "PLAYED", random);
        addMatch(result, "GHA-PL", "2024/2025", "GHA-KOT", "GHA-HOA",
                LocalDate.of(2025, 2, 9), "Matchday 18", "Baba Yara Stadium", 3, 2, "PLAYED", random);
        addMatch(result, "CAF-CL", "2025/2026", "EGY-AHL", "MAR-WYD",
                LocalDate.of(2026, 2, 15), "Group Stage", "Cairo International Stadium", 2, 2, "PLAYED", random);
        addMatch(result, "EGY-PL", "2026/2027", "EGY-ZAM", "EGY-MAS",
                null, "Matchday 5", "Cairo International Stadium", null, null, "SCHEDULED", random);
    }

    private static void addMatch(CareerResult result, String competitionCode, String seasonName, String homeClubCode,
                                  String awayClubCode, LocalDate date, String round, String venue, Integer homeScore,
                                  Integer awayScore, String status, Random random) {
        MatchRow m = new MatchRow();
        m.competitionCode = competitionCode;
        m.seasonName = seasonName;
        m.homeClubCode = homeClubCode;
        m.awayClubCode = awayClubCode;
        m.matchDate = date;
        m.round = round;
        m.venue = venue;
        m.homeScore = homeScore;
        m.awayScore = awayScore;
        m.status = status;
        m.verificationStatus = RandomUtil.verificationStatus(random);
        result.matches.add(m);
    }
}
