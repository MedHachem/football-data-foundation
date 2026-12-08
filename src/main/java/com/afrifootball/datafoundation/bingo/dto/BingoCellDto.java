package com.afrifootball.datafoundation.bingo.dto;

public record BingoCellDto(
        Long id,
        int row,
        int col,
        String category,
        String difficulty,
        int points,
        String promptText,
        boolean answered,
        Boolean correct,
        Long submittedPlayerId,
        String submittedPlayerName
) {
}
