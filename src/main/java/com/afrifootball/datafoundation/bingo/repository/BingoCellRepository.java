package com.afrifootball.datafoundation.bingo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.bingo.entity.BingoCell;

public interface BingoCellRepository extends JpaRepository<BingoCell, Long> {

    @EntityGraph(attributePaths = {"category", "club", "club.country", "country", "competition", "playerPosition"})
    List<BingoCell> findByChallenge_IdOrderByRowIndexAscColIndexAsc(Long challengeId);

    long countByChallenge_Id(Long challengeId);
}
