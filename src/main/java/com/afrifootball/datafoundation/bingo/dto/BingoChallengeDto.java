package com.afrifootball.datafoundation.bingo.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Returned by both "today's challenge" and "session progress" - the two are the same shape, one with a session attached, one without. */
public record BingoChallengeDto(
        Long challengeId,
        LocalDate challengeDate,
        Instant expiresAt,
        String minVerificationStatus,
        Long sessionId,
        String sessionStatus,
        int totalScore,
        int answeredCount,
        int totalCells,
        List<BingoCellDto> cells
) {
}
