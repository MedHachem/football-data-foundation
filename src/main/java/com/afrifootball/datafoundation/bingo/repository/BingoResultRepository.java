package com.afrifootball.datafoundation.bingo.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.afrifootball.datafoundation.bingo.entity.BingoResult;

public interface BingoResultRepository extends JpaRepository<BingoResult, Long> {

    @EntityGraph(attributePaths = "challenge")
    Optional<BingoResult> findBySession_Id(Long sessionId);

    @EntityGraph(attributePaths = "challenge")
    Page<BingoResult> findByParticipantIdOrderByCompletedAtDesc(UUID participantId, Pageable pageable);
}
