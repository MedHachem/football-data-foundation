package com.afrifootball.datafoundation.bingo.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.bingo.entity.BingoChallenge;

public interface BingoChallengeRepository extends JpaRepository<BingoChallenge, Long> {

    Optional<BingoChallenge> findByChallengeDate(LocalDate challengeDate);
}
