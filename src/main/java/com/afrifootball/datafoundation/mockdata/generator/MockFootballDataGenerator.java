package com.afrifootball.datafoundation.mockdata.generator;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import com.afrifootball.datafoundation.mockdata.generator.CareerFactory.CareerResult;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.Alias;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.ClubSpell;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.GenPlayer;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.MatchRow;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.Participation;
import com.afrifootball.datafoundation.mockdata.generator.GeneratedModel.Trophy;
import com.afrifootball.datafoundation.mockdata.generator.ReferenceCatalog.ClubRef;
import com.afrifootball.datafoundation.mockdata.generator.ReferenceCatalog.CompetitionRef;
import com.afrifootball.datafoundation.mockdata.generator.ReferenceCatalog.SeasonRef;

/**
 * Offline tool (not a Spring bean, never runs inside the application) that produces the
 * dev-profile CSV seed files under {@code src/main/resources/seed/dev}.
 *
 * <p>Run it with {@code mvn exec:java -Dexec.mainClass=com.afrifootball.datafoundation.mockdata.generator.MockFootballDataGenerator}
 * to regenerate the dataset. It uses a fixed random seed, so re-running it without
 * changing this package produces byte-identical output - the seed files are checked into
 * git precisely so the dataset is reviewable and diffable like any other code change.
 *
 * <p>Every row this tool produces is synthetic test data. See {@code seed/dev/README.md}.
 */
public final class MockFootballDataGenerator {

    private static final long SEED = 42L;

    private MockFootballDataGenerator() {
    }

    public static void main(String[] args) throws IOException {
        Path outputDir = args.length > 0 ? Path.of(args[0]) : Path.of("src/main/resources/seed/dev");
        Files.createDirectories(outputDir);
        Random random = new Random(SEED);

        writeClubs(outputDir, random);
        writeCompetitions(outputDir, random);
        writeSeasons(outputDir, random);
        writeCompetitionSeasons(outputDir, random);

        List<GenPlayer> players = PlayerFactory.generatePlayers(random);
        writePlayers(outputDir, players);

        List<Alias> aliases = PlayerFactory.generateAliases(players, random);
        writeAliases(outputDir, aliases);

        CareerResult career = CareerFactory.generate(players, random);
        writeClubHistory(outputDir, career.clubHistory);
        writeParticipations(outputDir, career.participations);
        writeTrophies(outputDir, career.trophies);
        writeMatches(outputDir, career.matches);

        printSummary(players, aliases, career);
    }

    private static String s(Object value) {
        return value == null ? "" : value.toString();
    }

    private static CSVPrinter printer(Path outputDir, String fileName, String... headers) throws IOException {
        Writer writer = Files.newBufferedWriter(outputDir.resolve(fileName), StandardCharsets.UTF_8);
        return new CSVPrinter(writer, CSVFormat.DEFAULT.builder().setHeader(headers).build());
    }

    private static void writeClubs(Path outputDir, Random random) throws IOException {
        try (CSVPrinter p = printer(outputDir, "01_clubs.csv", "club_code", "name", "short_name", "country_iso3",
                "city", "founded_year", "is_active", "verification_status")) {
            for (ClubRef c : ReferenceCatalog.CLUBS) {
                p.printRecord(c.code(), c.name(), c.shortName(), c.countryIso3(), c.city(), c.foundedYear(),
                        "true", RandomUtil.verificationStatus(random));
            }
        }
    }

    private static void writeCompetitions(Path outputDir, Random random) throws IOException {
        try (CSVPrinter p = printer(outputDir, "02_competitions.csv", "competition_code", "name", "short_name",
                "type", "country_iso3", "confederation", "tier", "verification_status")) {
            for (CompetitionRef c : ReferenceCatalog.COMPETITIONS) {
                p.printRecord(c.code(), c.name(), c.shortName(), c.type(), s(c.countryIso3()), c.confederation(),
                        s(c.tier()), RandomUtil.verificationStatus(random));
            }
        }
    }

    private static void writeSeasons(Path outputDir, Random random) throws IOException {
        try (CSVPrinter p = printer(outputDir, "03_seasons.csv", "season_name", "start_date", "end_date",
                "verification_status")) {
            for (SeasonRef season : ReferenceCatalog.SEASONS) {
                p.printRecord(season.name(), season.start(), season.end(), RandomUtil.verificationStatus(random));
            }
        }
    }

    private static void writeCompetitionSeasons(Path outputDir, Random random) throws IOException {
        try (CSVPrinter p = printer(outputDir, "04_competition_seasons.csv", "competition_code", "season_name",
                "start_date", "end_date", "is_active", "verification_status")) {
            for (CompetitionRef competition : ReferenceCatalog.COMPETITIONS) {
                boolean isAfcon = "AFCON".equals(competition.code());
                for (SeasonRef season : ReferenceCatalog.SEASONS) {
                    if (isAfcon && !ReferenceCatalog.AFCON_SEASONS.contains(season.name())) {
                        continue; // AFCON does not run every season - modelled by simply omitting the row
                    }
                    p.printRecord(competition.code(), season.name(), "", "", "true",
                            RandomUtil.verificationStatus(random));
                }
            }
        }
    }

    private static void writePlayers(Path outputDir, List<GenPlayer> players) throws IOException {
        try (CSVPrinter p = printer(outputDir, "05_players.csv", "player_code", "first_name", "last_name",
                "display_name", "date_of_birth", "dob_confidence", "gender", "nationality_iso3",
                "secondary_nationality_iso3", "position_code", "height_cm", "is_retired", "verification_status")) {
            for (GenPlayer player : players) {
                p.printRecord(player.code, player.firstName, player.lastName, player.displayName, s(player.dob),
                        player.dobConfidence, player.gender, player.nationalityIso3,
                        s(player.secondaryNationalityIso3), s(player.positionCode), s(player.heightCm),
                        player.retired, player.verificationStatus);
            }
        }
    }

    private static void writeAliases(Path outputDir, List<Alias> aliases) throws IOException {
        try (CSVPrinter p = printer(outputDir, "06_player_aliases.csv", "player_code", "alias_name", "alias_type",
                "locale", "is_primary")) {
            for (Alias alias : aliases) {
                p.printRecord(alias.playerCode, alias.aliasName, alias.aliasType, s(alias.locale), alias.isPrimary);
            }
        }
    }

    private static void writeClubHistory(Path outputDir, List<ClubSpell> spells) throws IOException {
        try (CSVPrinter p = printer(outputDir, "07_player_club_history.csv", "player_code", "club_code",
                "season_name", "start_date", "end_date", "start_date_confidence", "end_date_confidence",
                "transfer_type", "shirt_number", "appearances", "goals", "assists", "is_current",
                "verification_status")) {
            for (ClubSpell spell : spells) {
                p.printRecord(spell.playerCode, spell.clubCode, s(spell.seasonName), s(spell.start), s(spell.end),
                        spell.startConfidence, spell.endConfidence, spell.transferType, s(spell.shirtNumber),
                        s(spell.appearances), s(spell.goals), s(spell.assists), spell.current,
                        spell.verificationStatus);
            }
        }
    }

    private static void writeParticipations(Path outputDir, List<Participation> participations) throws IOException {
        try (CSVPrinter p = printer(outputDir, "08_player_competition_participations.csv", "player_code",
                "competition_code", "season_name", "side", "club_code", "country_iso3", "appearances", "goals",
                "assists", "minutes_played", "verification_status")) {
            for (Participation participation : participations) {
                p.printRecord(participation.playerCode, participation.competitionCode, participation.seasonName,
                        participation.side, s(participation.clubCode), s(participation.countryIso3),
                        s(participation.appearances), s(participation.goals), s(participation.assists),
                        s(participation.minutesPlayed), participation.verificationStatus);
            }
        }
    }

    private static void writeTrophies(Path outputDir, List<Trophy> trophies) throws IOException {
        try (CSVPrinter p = printer(outputDir, "09_player_trophies.csv", "player_code", "competition_code",
                "season_name", "trophy_type", "club_code", "country_iso3", "award_name", "awarded_date",
                "verification_status")) {
            for (Trophy trophy : trophies) {
                p.printRecord(trophy.playerCode, trophy.competitionCode, trophy.seasonName, trophy.trophyType,
                        s(trophy.clubCode), s(trophy.countryIso3), s(trophy.awardName), s(trophy.awardedDate),
                        trophy.verificationStatus);
            }
        }
    }

    private static void writeMatches(Path outputDir, List<MatchRow> matches) throws IOException {
        try (CSVPrinter p = printer(outputDir, "10_matches.csv", "competition_code", "season_name",
                "home_club_code", "away_club_code", "match_date", "round", "venue", "home_score", "away_score",
                "status", "verification_status")) {
            for (MatchRow match : matches) {
                p.printRecord(match.competitionCode, match.seasonName, match.homeClubCode, match.awayClubCode,
                        s(match.matchDate), match.round, match.venue, s(match.homeScore), s(match.awayScore),
                        match.status, match.verificationStatus);
            }
        }
    }

    private static void printSummary(List<GenPlayer> players, List<Alias> aliases, CareerResult career) {
        System.out.println("Mock dataset generated:");
        System.out.println("  clubs                  = " + ReferenceCatalog.CLUBS.size());
        System.out.println("  competitions            = " + ReferenceCatalog.COMPETITIONS.size());
        System.out.println("  seasons                 = " + ReferenceCatalog.SEASONS.size());
        System.out.println("  players                 = " + players.size());
        System.out.println("  aliases                 = " + aliases.size());
        System.out.println("  player_club_history     = " + career.clubHistory.size());
        System.out.println("  competition_participation = " + career.participations.size());
        System.out.println("  trophies                = " + career.trophies.size());
        System.out.println("  matches                 = " + career.matches.size());
    }
}
