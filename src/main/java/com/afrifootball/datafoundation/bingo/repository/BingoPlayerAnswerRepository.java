package com.afrifootball.datafoundation.bingo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.bingo.entity.BingoPlayerAnswer;

public interface BingoPlayerAnswerRepository extends JpaRepository<BingoPlayerAnswer, Long> {

    @EntityGraph(attributePaths = {"cell", "cell.category", "cell.club", "cell.country", "cell.competition",
            "cell.playerPosition", "player", "player.nationality", "player.primaryPosition"})
    List<BingoPlayerAnswer> findBySession_Id(Long sessionId);

    boolean existsBySession_IdAndCell_Id(Long sessionId, Long cellId);

    boolean existsBySession_IdAndPlayer_Id(Long sessionId, Long playerId);

    long countBySession_Id(Long sessionId);
}
