package com.afrifootball.datafoundation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.entity.Competition;
import com.afrifootball.datafoundation.entity.CompetitionType;

public interface CompetitionRepository extends JpaRepository<Competition, Long> {

    @EntityGraph(attributePaths = "country")
    List<Competition> findByType(CompetitionType type);

    @EntityGraph(attributePaths = "country")
    @Override
    List<Competition> findAll();
}
