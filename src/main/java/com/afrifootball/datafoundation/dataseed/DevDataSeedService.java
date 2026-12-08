package com.afrifootball.datafoundation.dataseed;

import static com.afrifootball.datafoundation.dataseed.CsvValues.boolVal;
import static com.afrifootball.datafoundation.dataseed.CsvValues.dateVal;
import static com.afrifootball.datafoundation.dataseed.CsvValues.intVal;
import static com.afrifootball.datafoundation.dataseed.CsvValues.str;

import java.io.IOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads the dev mock dataset CSV files (see {@code seed/dev/README.md}) into the schema
 * Flyway created, resolving each row's natural-key references (club_code, player_code,
 * season_name, ...) to the database-generated primary keys as it goes.
 *
 * <p>Every row this service inserts gets {@code is_synthetic = true} and the "Synthetic
 * Mock Data Generator" data source. Re-seeding only ever deletes and re-inserts rows this
 * flag identifies as synthetic - any row a developer has manually added to test
 * progressive real-data import is left untouched.
 */
@Service
class DevDataSeedService {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeedService.class);
    private static final String MOCK_SOURCE_NAME = "Synthetic Mock Data Generator";

    private final JdbcTemplate jdbc;
    private final ResourceLoader resourceLoader;
    private final CsvSeedReader csvSeedReader = new CsvSeedReader();

    DevDataSeedService(JdbcTemplate jdbc, ResourceLoader resourceLoader) {
        this.jdbc = jdbc;
        this.resourceLoader = resourceLoader;
    }

    @Transactional
    void reseed(String location) throws IOException {
        deleteExistingSyntheticRows();

        long mockSourceId = requireId("SELECT id FROM data_source WHERE name = ?", MOCK_SOURCE_NAME);
        Map<String, Long> countryIds = loadLookup("SELECT iso3_code, id FROM country");
        Map<String, Long> positionIds = loadLookup("SELECT code, id FROM player_position");

        Map<String, Long> clubIds = loadClubs(resource(location, "01_clubs.csv"), countryIds, mockSourceId);
        Map<String, Long> competitionIds = loadCompetitions(resource(location, "02_competitions.csv"), countryIds, mockSourceId);
        Map<String, Long> seasonIds = loadSeasons(resource(location, "03_seasons.csv"), mockSourceId);
        Map<String, Long> competitionSeasonIds = loadCompetitionSeasons(
                resource(location, "04_competition_seasons.csv"), competitionIds, seasonIds, mockSourceId);
        Map<String, Long> playerIds = loadPlayers(
                resource(location, "05_players.csv"), countryIds, positionIds, mockSourceId);
        loadAliases(resource(location, "06_player_aliases.csv"), playerIds, mockSourceId);
        loadClubHistory(resource(location, "07_player_club_history.csv"), playerIds, clubIds, seasonIds, mockSourceId);
        loadParticipations(resource(location, "08_player_competition_participations.csv"), playerIds,
                competitionSeasonIds, clubIds, countryIds, mockSourceId);
        loadTrophies(resource(location, "09_player_trophies.csv"), playerIds, competitionSeasonIds, clubIds,
                countryIds, mockSourceId);
        loadMatches(resource(location, "10_matches.csv"), competitionSeasonIds, clubIds, mockSourceId);

        log.info("Dev mock dataset loaded: {} clubs, {} competitions, {} seasons, {} players",
                clubIds.size(), competitionIds.size(), seasonIds.size(), playerIds.size());
    }

    String computeChecksum(String location) throws IOException {
        return csvSeedReader.checksum(csvSeedReader.listSeedFiles(location));
    }

    int countSeedFiles(String location) throws IOException {
        return csvSeedReader.listSeedFiles(location).size();
    }

    @Transactional
    void recordSeedMetadata(String checksum, int rowCount) {
        jdbc.update("DELETE FROM dev_seed_metadata WHERE seed_file = ?", "ALL");
        jdbc.update("INSERT INTO dev_seed_metadata (seed_file, checksum, row_count) VALUES (?, ?, ?)",
                "ALL", checksum, rowCount);
    }

    String loadedChecksum() {
        List<String> rows = jdbc.queryForList(
                "SELECT checksum FROM dev_seed_metadata WHERE seed_file = ?", String.class, "ALL");
        return rows.isEmpty() ? null : rows.get(0);
    }

    // ---- deletion (synthetic rows only, children before parents) ----------

    private void deleteExistingSyntheticRows() {
        String[] statements = {
                "DELETE FROM player_match_appearance WHERE is_synthetic = true",
                "DELETE FROM match WHERE is_synthetic = true",
                "DELETE FROM player_trophy WHERE is_synthetic = true",
                "DELETE FROM player_competition_participation WHERE is_synthetic = true",
                "DELETE FROM player_club_history WHERE is_synthetic = true",
                "DELETE FROM player_alias WHERE is_synthetic = true",
                "DELETE FROM player WHERE is_synthetic = true",
                "DELETE FROM competition_season WHERE is_synthetic = true",
                "DELETE FROM season WHERE is_synthetic = true",
                "DELETE FROM competition WHERE is_synthetic = true",
                "DELETE FROM club WHERE is_synthetic = true",
        };
        for (String sql : statements) {
            jdbc.update(sql);
        }
    }

    // ---- per-table loaders --------------------------------------------

    private Map<String, Long> loadClubs(Resource resource, Map<String, Long> countryIds, long sourceId) throws IOException {
        Map<String, Long> ids = new HashMap<>();
        for (CSVRecord r : csvSeedReader.read(resource)) {
            String code = r.get("club_code");
            Long id = jdbc.queryForObject(
                    """
                    INSERT INTO club (name, short_name, country_id, city, founded_year, is_active,
                                       is_synthetic, data_source_id, verification_status)
                    VALUES (?, ?, ?, ?, ?, ?, true, ?, ?)
                    RETURNING id
                    """,
                    Long.class,
                    r.get("name"), str(r, "short_name"), countryIds.get(r.get("country_iso3")), str(r, "city"),
                    intVal(r, "founded_year"), boolVal(r, "is_active"), sourceId, r.get("verification_status"));
            ids.put(code, id);
        }
        return ids;
    }

    private Map<String, Long> loadCompetitions(Resource resource, Map<String, Long> countryIds, long sourceId) throws IOException {
        Map<String, Long> ids = new HashMap<>();
        for (CSVRecord r : csvSeedReader.read(resource)) {
            String code = r.get("competition_code");
            String countryIso3 = str(r, "country_iso3");
            Long id = jdbc.queryForObject(
                    """
                    INSERT INTO competition (name, short_name, type, country_id, confederation, tier,
                                              is_synthetic, data_source_id, verification_status)
                    VALUES (?, ?, ?, ?, ?, ?, true, ?, ?)
                    RETURNING id
                    """,
                    Long.class,
                    r.get("name"), str(r, "short_name"), r.get("type"),
                    countryIso3 == null ? null : countryIds.get(countryIso3), str(r, "confederation"),
                    intVal(r, "tier"), sourceId, r.get("verification_status"));
            ids.put(code, id);
        }
        return ids;
    }

    private Map<String, Long> loadSeasons(Resource resource, long sourceId) throws IOException {
        Map<String, Long> ids = new HashMap<>();
        for (CSVRecord r : csvSeedReader.read(resource)) {
            String name = r.get("season_name");
            Long id = jdbc.queryForObject(
                    """
                    INSERT INTO season (name, start_date, end_date, is_synthetic, data_source_id, verification_status)
                    VALUES (?, ?, ?, true, ?, ?)
                    RETURNING id
                    """,
                    Long.class,
                    name, dateVal(r, "start_date"), dateVal(r, "end_date"), sourceId, r.get("verification_status"));
            ids.put(name, id);
        }
        return ids;
    }

    private Map<String, Long> loadCompetitionSeasons(Resource resource, Map<String, Long> competitionIds,
                                                       Map<String, Long> seasonIds, long sourceId) throws IOException {
        Map<String, Long> ids = new HashMap<>();
        for (CSVRecord r : csvSeedReader.read(resource)) {
            String competitionCode = r.get("competition_code");
            String seasonName = r.get("season_name");
            Long id = jdbc.queryForObject(
                    """
                    INSERT INTO competition_season (competition_id, season_id, start_date, end_date, is_active,
                                                      is_synthetic, data_source_id, verification_status)
                    VALUES (?, ?, ?, ?, ?, true, ?, ?)
                    RETURNING id
                    """,
                    Long.class,
                    competitionIds.get(competitionCode), seasonIds.get(seasonName), dateVal(r, "start_date"),
                    dateVal(r, "end_date"), boolVal(r, "is_active"), sourceId, r.get("verification_status"));
            ids.put(competitionCode + "|" + seasonName, id);
        }
        return ids;
    }

    private Map<String, Long> loadPlayers(Resource resource, Map<String, Long> countryIds,
                                           Map<String, Long> positionIds, long sourceId) throws IOException {
        Map<String, Long> ids = new HashMap<>();
        for (CSVRecord r : csvSeedReader.read(resource)) {
            String code = r.get("player_code");
            String positionCode = str(r, "position_code");
            String secondaryNationality = str(r, "secondary_nationality_iso3");
            Long id = jdbc.queryForObject(
                    """
                    INSERT INTO player (first_name, last_name, display_name, date_of_birth, date_of_birth_confidence,
                                         gender, nationality_country_id, secondary_nationality_country_id,
                                         primary_position_id, height_cm, is_retired,
                                         is_synthetic, data_source_id, verification_status)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, true, ?, ?)
                    RETURNING id
                    """,
                    Long.class,
                    r.get("first_name"), r.get("last_name"), r.get("display_name"), dateVal(r, "date_of_birth"),
                    r.get("dob_confidence"), r.get("gender"), countryIds.get(r.get("nationality_iso3")),
                    secondaryNationality == null ? null : countryIds.get(secondaryNationality),
                    positionCode == null ? null : positionIds.get(positionCode), intVal(r, "height_cm"),
                    boolVal(r, "is_retired"), sourceId, r.get("verification_status"));
            ids.put(code, id);
        }
        return ids;
    }

    private void loadAliases(Resource resource, Map<String, Long> playerIds, long sourceId) throws IOException {
        for (CSVRecord r : csvSeedReader.read(resource)) {
            jdbc.update(
                    """
                    INSERT INTO player_alias (player_id, alias_name, alias_type, locale, is_primary,
                                               is_synthetic, data_source_id)
                    VALUES (?, ?, ?, ?, ?, true, ?)
                    """,
                    playerIds.get(r.get("player_code")), r.get("alias_name"), r.get("alias_type"),
                    str(r, "locale"), boolVal(r, "is_primary"), sourceId);
        }
    }

    private void loadClubHistory(Resource resource, Map<String, Long> playerIds, Map<String, Long> clubIds,
                                  Map<String, Long> seasonIds, long sourceId) throws IOException {
        for (CSVRecord r : csvSeedReader.read(resource)) {
            String seasonName = str(r, "season_name");
            jdbc.update(
                    """
                    INSERT INTO player_club_history (player_id, club_id, season_id, start_date, end_date,
                                                       start_date_confidence, end_date_confidence, transfer_type,
                                                       shirt_number, appearances, goals, assists, is_current,
                                                       is_synthetic, data_source_id, verification_status)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, true, ?, ?)
                    """,
                    playerIds.get(r.get("player_code")), clubIds.get(r.get("club_code")),
                    seasonName == null ? null : seasonIds.get(seasonName), dateVal(r, "start_date"),
                    dateVal(r, "end_date"), r.get("start_date_confidence"), r.get("end_date_confidence"),
                    r.get("transfer_type"), intVal(r, "shirt_number"), intVal(r, "appearances"),
                    intVal(r, "goals"), intVal(r, "assists"), boolVal(r, "is_current"), sourceId,
                    r.get("verification_status"));
        }
    }

    private void loadParticipations(Resource resource, Map<String, Long> playerIds,
                                     Map<String, Long> competitionSeasonIds, Map<String, Long> clubIds,
                                     Map<String, Long> countryIds, long sourceId) throws IOException {
        for (CSVRecord r : csvSeedReader.read(resource)) {
            String clubCode = str(r, "club_code");
            String countryIso3 = str(r, "country_iso3");
            String editionKey = r.get("competition_code") + "|" + r.get("season_name");
            jdbc.update(
                    """
                    INSERT INTO player_competition_participation (player_id, competition_season_id, club_id,
                                                                     country_id, appearances, goals, assists,
                                                                     minutes_played, is_synthetic, data_source_id,
                                                                     verification_status)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, true, ?, ?)
                    """,
                    playerIds.get(r.get("player_code")), competitionSeasonIds.get(editionKey),
                    clubCode == null ? null : clubIds.get(clubCode),
                    countryIso3 == null ? null : countryIds.get(countryIso3), intVal(r, "appearances"),
                    intVal(r, "goals"), intVal(r, "assists"), intVal(r, "minutes_played"), sourceId,
                    r.get("verification_status"));
        }
    }

    private void loadTrophies(Resource resource, Map<String, Long> playerIds, Map<String, Long> competitionSeasonIds,
                               Map<String, Long> clubIds, Map<String, Long> countryIds, long sourceId) throws IOException {
        for (CSVRecord r : csvSeedReader.read(resource)) {
            String clubCode = str(r, "club_code");
            String countryIso3 = str(r, "country_iso3");
            String editionKey = r.get("competition_code") + "|" + r.get("season_name");
            jdbc.update(
                    """
                    INSERT INTO player_trophy (player_id, competition_season_id, trophy_type, club_id, country_id,
                                                award_name, awarded_date, is_synthetic, data_source_id,
                                                verification_status)
                    VALUES (?, ?, ?, ?, ?, ?, ?, true, ?, ?)
                    """,
                    playerIds.get(r.get("player_code")), competitionSeasonIds.get(editionKey), r.get("trophy_type"),
                    clubCode == null ? null : clubIds.get(clubCode),
                    countryIso3 == null ? null : countryIds.get(countryIso3), str(r, "award_name"),
                    dateVal(r, "awarded_date"), sourceId, r.get("verification_status"));
        }
    }

    private void loadMatches(Resource resource, Map<String, Long> competitionSeasonIds, Map<String, Long> clubIds,
                              long sourceId) throws IOException {
        for (CSVRecord r : csvSeedReader.read(resource)) {
            String editionKey = r.get("competition_code") + "|" + r.get("season_name");
            jdbc.update(
                    """
                    INSERT INTO match (competition_season_id, home_club_id, away_club_id, match_date, round, venue,
                                        home_score, away_score, status, is_synthetic, data_source_id,
                                        verification_status)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, true, ?, ?)
                    """,
                    competitionSeasonIds.get(editionKey), clubIds.get(r.get("home_club_code")),
                    clubIds.get(r.get("away_club_code")), dateVal(r, "match_date"), str(r, "round"),
                    str(r, "venue"), intVal(r, "home_score"), intVal(r, "away_score"), r.get("status"), sourceId,
                    r.get("verification_status"));
        }
    }

    // ---- helpers -----------------------------------------------------

    private Resource resource(String location, String fileName) {
        return resourceLoader.getResource(location + "/" + fileName);
    }

    private long requireId(String sql, String name) {
        List<Long> ids = jdbc.queryForList(sql, Long.class, name);
        if (ids.isEmpty()) {
            throw new IllegalStateException("Reference row not found: " + name
                    + " - has V20__reference_data_seed.sql been applied?");
        }
        return ids.get(0);
    }

    private Map<String, Long> loadLookup(String sql) {
        Map<String, Long> map = new HashMap<>();
        jdbc.query(sql, rs -> {
            map.put(rs.getString(1), rs.getLong(2));
        });
        return map;
    }
}
