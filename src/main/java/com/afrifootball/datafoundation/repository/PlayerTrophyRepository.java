package com.afrifootball.datafoundation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.afrifootball.datafoundation.entity.Player;
import com.afrifootball.datafoundation.entity.PlayerTrophy;

public interface PlayerTrophyRepository extends JpaRepository<PlayerTrophy, Long> {

    @EntityGraph(attributePaths = {"competitionSeason", "competitionSeason.competition", "competitionSeason.season",
            "club", "country"})
    List<PlayerTrophy> findByPlayer_IdOrderByAwardedDateAsc(Long playerId);

    @EntityGraph(attributePaths = {"player", "player.nationality"})
    List<PlayerTrophy> findByCompetitionSeason_Id(Long competitionSeasonId);

    @EntityGraph(attributePaths = {"player", "player.nationality", "competitionSeason"})
    List<PlayerTrophy> findByClub_Id(Long clubId);

    /** Eligibility check: has this player won anything (team trophy or individual award) in ANY edition of this competition. */
    @Query("""
            SELECT CASE WHEN COUNT(t) > 0 THEN true ELSE false END
            FROM PlayerTrophy t
            WHERE t.player.id = :playerId AND t.competitionSeason.competition.id = :competitionId
            """)
    boolean existsByPlayerAndCompetition(@Param("playerId") Long playerId, @Param("competitionId") Long competitionId);

    /** Pool size for Bingo's challenge generator (how many trophy rows exist for any edition of this competition). */
    long countByCompetitionSeason_Competition_Id(Long competitionId);

    /** Bingo's "candidate player" picker: every distinct player who has won a trophy/award in any edition of this competition. */
    @Query("SELECT DISTINCT t.player FROM PlayerTrophy t WHERE t.competitionSeason.competition.id = :competitionId")
    List<Player> findDistinctPlayersByCompetitionId(@Param("competitionId") Long competitionId);
}
