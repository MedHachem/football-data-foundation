package com.afrifootball.datafoundation.bingo.dto;

/**
 * One randomly-picked player who is known to satisfy at least one of a session's still-
 * unanswered cells - deliberately does NOT say which cell(s) that is; the player has to work
 * that out by placing them, same as every other answer. See {@code BingoAnswerService
 * #getCandidatePlayer}.
 */
public record CandidatePlayerDto(
        Long playerId,
        String displayName,
        String nationalityIso3,
        String nationalityName,
        String positionCode,
        String positionName,
        int candidatesRemaining
) {
}
