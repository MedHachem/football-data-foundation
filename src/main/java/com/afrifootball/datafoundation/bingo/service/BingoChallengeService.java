package com.afrifootball.datafoundation.bingo.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.bingo.entity.BingoCategoryCode;
import com.afrifootball.datafoundation.bingo.entity.BingoCell;
import com.afrifootball.datafoundation.bingo.entity.BingoCellCategory;
import com.afrifootball.datafoundation.bingo.entity.BingoChallenge;
import com.afrifootball.datafoundation.bingo.entity.BingoDifficulty;
import com.afrifootball.datafoundation.bingo.repository.BingoCellCategoryRepository;
import com.afrifootball.datafoundation.bingo.repository.BingoCellRepository;
import com.afrifootball.datafoundation.bingo.repository.BingoChallengeRepository;
import com.afrifootball.datafoundation.entity.Club;
import com.afrifootball.datafoundation.entity.Competition;
import com.afrifootball.datafoundation.entity.Country;
import com.afrifootball.datafoundation.entity.PlayerPosition;
import com.afrifootball.datafoundation.exception.NotFoundException;
import com.afrifootball.datafoundation.repository.ClubRepository;
import com.afrifootball.datafoundation.repository.CompetitionRepository;
import com.afrifootball.datafoundation.repository.CountryRepository;
import com.afrifootball.datafoundation.repository.PlayerClubHistoryRepository;
import com.afrifootball.datafoundation.repository.PlayerCompetitionParticipationRepository;
import com.afrifootball.datafoundation.repository.PlayerPositionRepository;
import com.afrifootball.datafoundation.repository.PlayerRepository;
import com.afrifootball.datafoundation.repository.PlayerTrophyRepository;

/**
 * Generates and retrieves daily Football Bingo challenges from the existing football data -
 * never writes to any football table, only reads clubs/countries/competitions/positions and
 * counts how many real players would satisfy each candidate criterion (see "Do not generate
 * fake real-world player histories" in the task brief: this service is purely a selector
 * over data that already exists).
 *
 * <h2>Daily uniqueness</h2>
 * {@code uq_bingo_challenge_date} (V22) is the actual guarantee. {@link #getOrCreateTodaysChallenge()}
 * checks-then-creates, which can race under concurrent requests on the very first request of
 * a new day; the loser of that race simply re-reads the winner's row rather than failing.
 *
 * <h2>Generation algorithm (documented, not just implemented)</h2>
 * <ol>
 *   <li>A {@link java.util.Random} seeded by {@code challengeDate.toEpochDay()} - deterministic
 *       per calendar day, so regenerating logic for the same date is reproducible in tests.</li>
 *   <li>16 cells are assigned categories by cycling the 5 {@link BingoCategoryCode} values and
 *       shuffling the cycle (keeps a roughly even 3-4-per-category spread, position randomized
 *       per day).</li>
 *   <li>For each cell, a concrete criterion (a specific club/country/competition/position) is
 *       picked at random and accepted only if at least {@value #MIN_ELIGIBLE_PLAYERS} real
 *       players would satisfy it and it hasn't already been used in this grid; after
 *       {@value #MAX_CRITERION_ATTEMPTS} failed attempts the cell falls back to NATIONALITY,
 *       which is always solvable given the mock dataset's spread across 10 countries.</li>
 *   <li>Difficulty is a fixed per-category tier (NATIONALITY/POSITION have the broadest pools
 *       so they're EASY; CLUB/COMPETITION are MEDIUM; TROPHY - the narrowest pool - is HARD),
 *       and points are a fixed per-difficulty value (see {@link #pointsFor}). This is a
 *       deliberately simple v1 heuristic, not a computed rarity score.</li>
 * </ol>
 */
@Service
public class BingoChallengeService {

    private static final int GRID_SIZE = 4;
    private static final int MIN_ELIGIBLE_PLAYERS = 2;
    private static final int MAX_CRITERION_ATTEMPTS = 20;

    private final BingoChallengeRepository challengeRepository;
    private final BingoCellRepository cellRepository;
    private final BingoCellCategoryRepository categoryRepository;
    private final ClubRepository clubRepository;
    private final CountryRepository countryRepository;
    private final CompetitionRepository competitionRepository;
    private final PlayerPositionRepository positionRepository;
    private final PlayerRepository playerRepository;
    private final PlayerClubHistoryRepository clubHistoryRepository;
    private final PlayerCompetitionParticipationRepository participationRepository;
    private final PlayerTrophyRepository trophyRepository;
    private final BingoProperties properties;

    public BingoChallengeService(BingoChallengeRepository challengeRepository, BingoCellRepository cellRepository,
                                  BingoCellCategoryRepository categoryRepository, ClubRepository clubRepository,
                                  CountryRepository countryRepository, CompetitionRepository competitionRepository,
                                  PlayerPositionRepository positionRepository, PlayerRepository playerRepository,
                                  PlayerClubHistoryRepository clubHistoryRepository,
                                  PlayerCompetitionParticipationRepository participationRepository,
                                  PlayerTrophyRepository trophyRepository, BingoProperties properties) {
        this.challengeRepository = challengeRepository;
        this.cellRepository = cellRepository;
        this.categoryRepository = categoryRepository;
        this.clubRepository = clubRepository;
        this.countryRepository = countryRepository;
        this.competitionRepository = competitionRepository;
        this.positionRepository = positionRepository;
        this.playerRepository = playerRepository;
        this.clubHistoryRepository = clubHistoryRepository;
        this.participationRepository = participationRepository;
        this.trophyRepository = trophyRepository;
        this.properties = properties;
    }

    @Transactional
    public BingoChallenge getOrCreateTodaysChallenge() {
        return getOrCreateChallengeForDate(LocalDate.now());
    }

    @Transactional
    public BingoChallenge getOrCreateChallengeForDate(LocalDate date) {
        return challengeRepository.findByChallengeDate(date)
                .orElseGet(() -> createChallenge(date));
    }

    @Transactional(readOnly = true)
    public BingoChallenge getChallenge(Long challengeId) {
        return challengeRepository.findById(challengeId)
                .orElseThrow(() -> new NotFoundException("Bingo challenge not found: " + challengeId));
    }

    @Transactional(readOnly = true)
    public List<BingoCell> getCells(Long challengeId) {
        return cellRepository.findByChallenge_IdOrderByRowIndexAscColIndexAsc(challengeId);
    }

    private BingoChallenge createChallenge(LocalDate date) {
        BingoChallenge challenge = new BingoChallenge();
        challenge.setChallengeDate(date);
        challenge.setGridSize((short) GRID_SIZE);
        challenge.setMinVerificationStatus(properties.getDefaultMinVerificationStatus());
        challenge.setExpiresAt(date.atStartOfDay(ZoneOffset.UTC).toInstant()
                .plus(Duration.ofHours(properties.getChallengeDurationHours())));

        try {
            challenge = challengeRepository.save(challenge);
        } catch (DataIntegrityViolationException raceLost) {
            // Another request generated and committed today's challenge first.
            return challengeRepository.findByChallengeDate(date).orElseThrow(() -> raceLost);
        }
        generateCells(challenge);
        return challenge;
    }

    private void generateCells(BingoChallenge challenge) {
        java.util.Random random = new java.util.Random(challenge.getChallengeDate().toEpochDay());
        List<BingoCategoryCode> categoryCycle = buildCategoryCycle(random);
        Set<String> usedCriteria = new HashSet<>();

        List<Club> clubs = clubRepository.findAll();
        List<Country> countries = countryRepository.findAll();
        List<Competition> competitions = competitionRepository.findAll();
        List<PlayerPosition> positions = positionRepository.findAll();

        int index = 0;
        for (short row = 0; row < GRID_SIZE; row++) {
            for (short col = 0; col < GRID_SIZE; col++) {
                BingoCategoryCode requestedCategory = categoryCycle.get(index++);
                BingoCell cell = buildCell(challenge, row, col, requestedCategory, random, clubs, countries,
                        competitions, positions, usedCriteria);
                cellRepository.save(cell);
            }
        }
    }

    private List<BingoCategoryCode> buildCategoryCycle(java.util.Random random) {
        BingoCategoryCode[] categories = BingoCategoryCode.values();
        List<BingoCategoryCode> cycle = new ArrayList<>(GRID_SIZE * GRID_SIZE);
        for (int i = 0; i < GRID_SIZE * GRID_SIZE; i++) {
            cycle.add(categories[i % categories.length]);
        }
        Collections.shuffle(cycle, random);
        return cycle;
    }

    private BingoCell buildCell(BingoChallenge challenge, short row, short col, BingoCategoryCode requestedCategory,
                                 java.util.Random random, List<Club> clubs, List<Country> countries,
                                 List<Competition> competitions, List<PlayerPosition> positions,
                                 Set<String> usedCriteria) {
        for (int attempt = 0; attempt < MAX_CRITERION_ATTEMPTS; attempt++) {
            boolean lastAttempt = attempt == MAX_CRITERION_ATTEMPTS - 1;
            BingoCategoryCode tryCategory = lastAttempt ? BingoCategoryCode.NATIONALITY : requestedCategory;
            CriterionPick pick = pickCriterion(tryCategory, random, clubs, countries, competitions, positions);
            if (pick != null && !usedCriteria.contains(pick.key()) && pick.eligibleCount() >= MIN_ELIGIBLE_PLAYERS) {
                usedCriteria.add(pick.key());
                return toCell(challenge, row, col, tryCategory, pick);
            }
        }
        throw new IllegalStateException("Could not generate a solvable Bingo cell for category " + requestedCategory
                + " - insufficient reference data (need at least " + MIN_ELIGIBLE_PLAYERS + " eligible players)");
    }

    private CriterionPick pickCriterion(BingoCategoryCode category, java.util.Random random, List<Club> clubs,
                                         List<Country> countries, List<Competition> competitions,
                                         List<PlayerPosition> positions) {
        return switch (category) {
            case CLUB -> {
                if (clubs.isEmpty()) {
                    yield null;
                }
                Club club = clubs.get(random.nextInt(clubs.size()));
                yield new CriterionPick(club, null, null, null,
                        clubHistoryRepository.countByClub_Id(club.getId()), "CLUB:" + club.getId(),
                        "Name a player who has played for " + club.getName());
            }
            case NATIONALITY -> {
                if (countries.isEmpty()) {
                    yield null;
                }
                Country country = countries.get(random.nextInt(countries.size()));
                yield new CriterionPick(null, country, null, null,
                        playerRepository.countByNationality_Id(country.getId()), "NATIONALITY:" + country.getId(),
                        "Name a player from " + country.getName());
            }
            case COMPETITION -> {
                if (competitions.isEmpty()) {
                    yield null;
                }
                Competition competition = competitions.get(random.nextInt(competitions.size()));
                yield new CriterionPick(null, null, competition, null,
                        participationRepository.countByCompetitionSeason_Competition_Id(competition.getId()),
                        "COMPETITION:" + competition.getId(),
                        "Name a player who has played in the " + competition.getName());
            }
            case TROPHY -> {
                if (competitions.isEmpty()) {
                    yield null;
                }
                Competition competition = competitions.get(random.nextInt(competitions.size()));
                yield new CriterionPick(null, null, competition, null,
                        trophyRepository.countByCompetitionSeason_Competition_Id(competition.getId()),
                        "TROPHY:" + competition.getId(),
                        "Name a player who has won a trophy or award in the " + competition.getName());
            }
            case POSITION -> {
                if (positions.isEmpty()) {
                    yield null;
                }
                PlayerPosition position = positions.get(random.nextInt(positions.size()));
                yield new CriterionPick(null, null, null, position,
                        playerRepository.countByPrimaryPosition_Code(position.getCode()), "POSITION:" + position.getId(),
                        "Name a player who plays as " + position.getName());
            }
        };
    }

    private BingoCell toCell(BingoChallenge challenge, short row, short col, BingoCategoryCode categoryCode,
                              CriterionPick pick) {
        BingoCellCategory category = categoryRepository.findByCode(categoryCode)
                .orElseThrow(() -> new IllegalStateException(
                        "Reference data missing: bingo_cell_category row for " + categoryCode
                                + " - has V21 been applied?"));

        BingoCell cell = new BingoCell();
        cell.setChallenge(challenge);
        cell.setRowIndex(row);
        cell.setColIndex(col);
        cell.setCategory(category);
        cell.setClub(pick.club());
        cell.setCountry(pick.country());
        cell.setCompetition(pick.competition());
        cell.setPlayerPosition(pick.position());

        BingoDifficulty difficulty = difficultyFor(categoryCode);
        cell.setDifficulty(difficulty);
        cell.setPoints(pointsFor(difficulty));
        cell.setPromptText(pick.promptText());
        return cell;
    }

    /** NATIONALITY/POSITION have the broadest pools (every player has one of each) -> EASY. CLUB/COMPETITION are narrower -> MEDIUM. TROPHY is narrowest -> HARD. */
    private BingoDifficulty difficultyFor(BingoCategoryCode category) {
        return switch (category) {
            case NATIONALITY, POSITION -> BingoDifficulty.EASY;
            case CLUB, COMPETITION -> BingoDifficulty.MEDIUM;
            case TROPHY -> BingoDifficulty.HARD;
        };
    }

    /** Documented scoring table: EASY=10, MEDIUM=20, HARD=30 points per correctly-answered cell. */
    static int pointsFor(BingoDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 10;
            case MEDIUM -> 20;
            case HARD -> 30;
        };
    }

    private record CriterionPick(Club club, Country country, Competition competition, PlayerPosition position,
                                  long eligibleCount, String key, String promptText) {
    }
}
