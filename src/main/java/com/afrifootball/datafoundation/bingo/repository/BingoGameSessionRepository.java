package com.afrifootball.datafoundation.bingo.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.bingo.entity.BingoGameSession;

public interface BingoGameSessionRepository extends JpaRepository<BingoGameSession, Long> {

    @EntityGraph(attributePaths = "challenge")
    Optional<BingoGameSession> findByChallenge_IdAndParticipantId(Long challengeId, UUID participantId);

    @EntityGraph(attributePaths = "challenge")
    @Override
    Optional<BingoGameSession> findById(Long id);

    @EntityGraph(attributePaths = "challenge")
    Page<BingoGameSession> findByParticipantIdOrderByStartedAtDesc(UUID participantId, Pageable pageable);
}
