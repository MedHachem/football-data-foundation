package com.afrifootball.datafoundation.bingo.dto;

import java.time.Instant;
import java.time.LocalDate;

/** Also used as the shape of each entry in "game history" - a result IS a finished history entry. */
public record BingoResultDto(
        Long sessionId,
        LocalDate challengeDate,
        int correctCount,
        int totalCells,
        int totalScore,
        Instant completedAt,
        Integer durationSeconds
) {
}
