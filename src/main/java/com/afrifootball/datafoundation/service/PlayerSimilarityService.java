package com.afrifootball.datafoundation.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.dto.SimilarityCandidateDto;
import com.afrifootball.datafoundation.entity.DuplicateFlagStatus;
import com.afrifootball.datafoundation.entity.DuplicateMatchBasis;
import com.afrifootball.datafoundation.entity.Player;
import com.afrifootball.datafoundation.entity.PlayerDuplicateFlag;
import com.afrifootball.datafoundation.repository.PlayerDuplicateFlagRepository;
import com.afrifootball.datafoundation.repository.PlayerRepository;
import com.afrifootball.datafoundation.util.NameNormalizer;

/**
 * Fuzzy name matching backed by Postgres {@code pg_trgm} - both an interactive "did you
 * mean" lookup and a batch duplicate-detection scan that populates
 * {@code player_duplicate_flag} (V16) for a human (or a future automated rule) to review.
 *
 * <p>Uses {@link JdbcTemplate} directly rather than JPQL: trigram {@code similarity()} and
 * the {@code %} operator are Postgres-specific and have no JPQL equivalent, and the result
 * needs a computed similarity score that doesn't belong on the {@link Player} entity.
 */
@Service
public class PlayerSimilarityService {

    private static final double DEFAULT_DUPLICATE_SCAN_THRESHOLD = 0.4;
    private static final int DOB_PROXIMITY_DAYS = 60;

    private final JdbcTemplate jdbc;
    private final PlayerRepository playerRepository;
    private final PlayerDuplicateFlagRepository duplicateFlagRepository;

    public PlayerSimilarityService(JdbcTemplate jdbc, PlayerRepository playerRepository,
                                    PlayerDuplicateFlagRepository duplicateFlagRepository) {
        this.jdbc = jdbc;
        this.playerRepository = playerRepository;
        this.duplicateFlagRepository = duplicateFlagRepository;
    }

    /** Interactive lookup: players whose name is similar to the query, most similar first. */
    @Transactional(readOnly = true)
    public List<SimilarityCandidateDto> findSimilarPlayers(String query, int limit) {
        String normalized = NameNormalizer.normalize(query);
        return jdbc.query(
                """
                SELECT id, display_name, similarity(normalized_name, ?) AS sim
                FROM player
                WHERE normalized_name % ?
                ORDER BY sim DESC
                LIMIT ?
                """,
                (rs, rowNum) -> new SimilarityCandidateDto(rs.getLong("id"), rs.getString("display_name"), rs.getDouble("sim")),
                normalized, normalized, limit);
    }

    /**
     * Batch scan for likely duplicate players: every pair whose normalized names are
     * trigram-similar above {@code threshold}, with a stronger match basis when their
     * dates of birth are also close. Idempotent - an existing flag for a pair (in either
     * order) is left untouched rather than duplicated (see uq_player_duplicate_pair, V16).
     *
     * @return number of new candidate flags created
     */
    @Transactional
    public int scanForDuplicateCandidates(double threshold) {
        List<Object[]> candidates = jdbc.query(
                """
                SELECT a.id AS id_a, b.id AS id_b, similarity(a.normalized_name, b.normalized_name) AS sim,
                       (a.date_of_birth IS NOT NULL AND b.date_of_birth IS NOT NULL
                            AND abs(a.date_of_birth - b.date_of_birth) <= ?) AS dob_close
                FROM player a
                JOIN player b ON a.id < b.id
                WHERE a.normalized_name % b.normalized_name
                  AND similarity(a.normalized_name, b.normalized_name) >= ?
                """,
                (rs, rowNum) -> new Object[]{rs.getLong("id_a"), rs.getLong("id_b"), rs.getDouble("sim"), rs.getBoolean("dob_close")},
                DOB_PROXIMITY_DAYS, threshold);

        int created = 0;
        for (Object[] row : candidates) {
            long idA = (Long) row[0];
            long idB = (Long) row[1];
            double similarity = (Double) row[2];
            boolean dobClose = (Boolean) row[3];

            if (duplicateFlagRepository.findExistingPair(idA, idB).isPresent()) {
                continue;
            }

            PlayerDuplicateFlag flag = new PlayerDuplicateFlag();
            flag.setPlayerA(playerRepository.getReferenceById(idA));
            flag.setPlayerB(playerRepository.getReferenceById(idB));
            flag.setSimilarityScore(BigDecimal.valueOf(similarity));
            flag.setMatchBasis(dobClose ? DuplicateMatchBasis.NAME_AND_DOB : DuplicateMatchBasis.NAME_TRIGRAM);
            flag.setStatus(DuplicateFlagStatus.PENDING);
            duplicateFlagRepository.save(flag);
            created++;
        }
        return created;
    }

    public int scanForDuplicateCandidates() {
        return scanForDuplicateCandidates(DEFAULT_DUPLICATE_SCAN_THRESHOLD);
    }
}
