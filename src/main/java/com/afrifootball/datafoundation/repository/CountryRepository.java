package com.afrifootball.datafoundation.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.entity.Country;

public interface CountryRepository extends JpaRepository<Country, Long> {

    Optional<Country> findByIso3Code(String iso3Code);
}
