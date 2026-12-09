package com.afrifootball.datafoundation.bingo.dto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Also used as the shape of each entry in "game history" - a result IS a finished history entry.
 * {@code sessionStatus} is COMPLETED or EXPIRED (a {@code BingoResult} only ever exists for a
 * finalized session - see {@code BingoAnswerService.finalizeSession}) - it's what lets a client
 * tell "every cell was answered" apart from "the clock ran out first", which {@code correctCount}/
 * {@code totalCells} alone can't: both are consistent with either outcome.
 */
public record BingoResultDto(
        Long sessionId,
        LocalDate challengeDate,
        String sessionStatus,
        int correctCount,
        int totalCells,
        int totalScore,
        Instant completedAt,
        Integer durationSeconds
) {
}
