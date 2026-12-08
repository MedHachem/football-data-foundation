package com.afrifootball.datafoundation.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.entity.PlayerPosition;

public interface PlayerPositionRepository extends JpaRepository<PlayerPosition, Long> {

    Optional<PlayerPosition> findByCode(String code);
}
