package com.afrifootball.datafoundation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.entity.Match;

public interface MatchRepository extends JpaRepository<Match, Long> {

    @EntityGraph(attributePaths = {"homeClub", "awayClub", "competitionSeason"})
    List<Match> findByCompetitionSeason_Id(Long competitionSeasonId);
}
