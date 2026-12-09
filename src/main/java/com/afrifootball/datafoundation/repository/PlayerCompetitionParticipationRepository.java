package com.afrifootball.datafoundation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.afrifootball.datafoundation.entity.Player;
import com.afrifootball.datafoundation.entity.PlayerCompetitionParticipation;

public interface PlayerCompetitionParticipationRepository extends JpaRepository<PlayerCompetitionParticipation, Long> {

    @EntityGraph(attributePaths = {"competitionSeason", "competitionSeason.competition", "competitionSeason.season",
            "club", "country"})
    List<PlayerCompetitionParticipation> findByPlayer_IdOrderByCompetitionSeason_Season_StartDateAsc(Long playerId);

    @EntityGraph(attributePaths = {"player", "player.nationality", "club", "country"})
    List<PlayerCompetitionParticipation> findByCompetitionSeason_Id(Long competitionSeasonId);

    @Query("""
            SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END
            FROM PlayerCompetitionParticipation p
            WHERE p.player.id = :playerId AND p.competitionSeason.id = :competitionSeasonId
            """)
    boolean existsByPlayerAndCompetitionSeason(@Param("playerId") Long playerId,
                                                @Param("competitionSeasonId") Long competitionSeasonId);

    /** Eligibility check: has this player participated in ANY edition of this competition. */
    @Query("""
            SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END
            FROM PlayerCompetitionParticipation p
            WHERE p.player.id = :playerId AND p.competitionSeason.competition.id = :competitionId
            """)
    boolean existsByPlayerAndCompetition(@Param("playerId") Long playerId, @Param("competitionId") Long competitionId);

    /** Pool size for Bingo's challenge generator (how many participation rows exist for any edition of this competition). */
    long countByCompetitionSeason_Competition_Id(Long competitionId);

    /** Bingo's "candidate player" picker: every distinct player who has participated in any edition of this competition. */
    @Query("SELECT DISTINCT p.player FROM PlayerCompetitionParticipation p WHERE p.competitionSeason.competition.id = :competitionId")
    List<Player> findDistinctPlayersByCompetitionId(@Param("competitionId") Long competitionId);
}
