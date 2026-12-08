package com.afrifootball.datafoundation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.entity.PlayerMatchAppearance;

public interface PlayerMatchAppearanceRepository extends JpaRepository<PlayerMatchAppearance, Long> {

    @EntityGraph(attributePaths = {"match", "club"})
    List<PlayerMatchAppearance> findByPlayer_Id(Long playerId);
}
