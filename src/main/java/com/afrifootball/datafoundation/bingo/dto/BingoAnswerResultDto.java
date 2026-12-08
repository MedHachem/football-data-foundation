package com.afrifootball.datafoundation.bingo.dto;

public record BingoAnswerResultDto(
        Long cellId,
        Long playerId,
        boolean correct,
        int pointsAwarded,
        String sessionStatus,
        int totalScore,
        int answeredCount,
        int totalCells
) {
}
