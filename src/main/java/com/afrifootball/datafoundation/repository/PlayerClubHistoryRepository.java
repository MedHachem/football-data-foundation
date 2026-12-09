package com.afrifootball.datafoundation.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.afrifootball.datafoundation.entity.Player;
import com.afrifootball.datafoundation.entity.PlayerClubHistory;

public interface PlayerClubHistoryRepository extends JpaRepository<PlayerClubHistory, Long> {

    @EntityGraph(attributePaths = {"club", "club.country", "season"})
    List<PlayerClubHistory> findByPlayer_IdOrderByStartDateAsc(Long playerId);

    @EntityGraph(attributePaths = {"player", "player.nationality"})
    List<PlayerClubHistory> findByClub_IdAndSeason_Id(Long clubId, Long seasonId);

    /**
     * Eligibility check: was this player registered at this club on this date, accounting
     * for an open-ended (still-current) spell. Used by PlayerEligibilityService instead of
     * loading the full history and filtering in Java.
     */
    @Query("""
            SELECT CASE WHEN COUNT(h) > 0 THEN true ELSE false END
            FROM PlayerClubHistory h
            WHERE h.player.id = :playerId AND h.club.id = :clubId
              AND h.startDate IS NOT NULL AND h.startDate <= :onDate
              AND (h.endDate IS NULL OR h.endDate >= :onDate)
            """)
    boolean wasPlayerAtClubOn(@Param("playerId") Long playerId, @Param("clubId") Long clubId,
                              @Param("onDate") LocalDate onDate);

    /** Eligibility check: has this player EVER been registered at this club, any date. */
    @Query("""
            SELECT CASE WHEN COUNT(h) > 0 THEN true ELSE false END
            FROM PlayerClubHistory h
            WHERE h.player.id = :playerId AND h.club.id = :clubId
            """)
    boolean existsByPlayerAndClub(@Param("playerId") Long playerId, @Param("clubId") Long clubId);

    /** Pool size for Bingo's challenge generator (how many history rows reference this club - a cheap upper-bound proxy for "how many players"). */
    long countByClub_Id(Long clubId);

    /** Bingo's "candidate player" picker: every distinct player who has ever been registered at this club. */
    @Query("SELECT DISTINCT h.player FROM PlayerClubHistory h WHERE h.club.id = :clubId")
    List<Player> findDistinctPlayersByClubId(@Param("clubId") Long clubId);
}
