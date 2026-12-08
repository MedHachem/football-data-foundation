package com.afrifootball.datafoundation.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.entity.Season;

public interface SeasonRepository extends JpaRepository<Season, Long> {

    Optional<Season> findByName(String name);

    List<Season> findAllByOrderByStartDateAsc();
}
