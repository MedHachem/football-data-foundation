package com.afrifootball.datafoundation.bingo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.bingo.entity.BingoPlayerAnswer;

public interface BingoPlayerAnswerRepository extends JpaRepository<BingoPlayerAnswer, Long> {

    @EntityGraph(attributePaths = {"cell", "cell.category", "cell.club", "cell.country", "cell.competition",
            "cell.playerPosition", "player", "player.nationality", "player.primaryPosition"})
    List<BingoPlayerAnswer> findBySession_Id(Long sessionId);

    /** The "already answered" check: a cell is locked once (and only once) it has a CORRECT answer - any number of prior incorrect attempts don't count (see V27). */
    boolean existsBySession_IdAndCell_IdAndCorrectTrue(Long sessionId, Long cellId);

    boolean existsBySession_IdAndPlayer_Id(Long sessionId, Long playerId);

    /** Cells resolved (not cells attempted) - a cell can have many incorrect attempts but at most one correct row (V27), so this equals "distinct cells correctly answered". */
    long countBySession_IdAndCorrectTrue(Long sessionId);
}
