package com.afrifootball.datafoundation.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.entity.CompetitionSeason;

public interface CompetitionSeasonRepository extends JpaRepository<CompetitionSeason, Long> {

    @EntityGraph(attributePaths = {"competition", "season"})
    List<CompetitionSeason> findByCompetition_IdOrderBySeason_StartDateAsc(Long competitionId);

    @EntityGraph(attributePaths = {"competition", "season"})
    Optional<CompetitionSeason> findByCompetition_IdAndSeason_Id(Long competitionId, Long seasonId);

    @EntityGraph(attributePaths = {"competition", "season"})
    List<CompetitionSeason> findBySeason_Id(Long seasonId);
}
