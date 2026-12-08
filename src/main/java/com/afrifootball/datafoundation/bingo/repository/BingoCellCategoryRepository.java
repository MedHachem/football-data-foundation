package com.afrifootball.datafoundation.bingo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.bingo.entity.BingoCategoryCode;
import com.afrifootball.datafoundation.bingo.entity.BingoCellCategory;

public interface BingoCellCategoryRepository extends JpaRepository<BingoCellCategory, Long> {

    Optional<BingoCellCategory> findByCode(BingoCategoryCode code);
}
