package com.afrifootball.datafoundation.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.entity.Club;

public interface ClubRepository extends JpaRepository<Club, Long> {

    @EntityGraph(attributePaths = "country")
    List<Club> findByCountry_Iso3Code(String iso3Code);

    @EntityGraph(attributePaths = "country")
    Page<Club> findByNormalizedNameStartingWith(String normalizedPrefix, Pageable pageable);

    @EntityGraph(attributePaths = "country")
    @Override
    Page<Club> findAll(Pageable pageable);
}
