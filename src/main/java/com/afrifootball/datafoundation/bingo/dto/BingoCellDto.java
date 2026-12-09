package com.afrifootball.datafoundation.bingo.dto;

/**
 * {@code entityCode}/{@code entityName} identify the concrete criterion behind {@code category}
 * (e.g. category=NATIONALITY, entityCode="NGA", entityName="Nigeria") - a stable, category-scoped
 * key a client can use to look up a flag/crest/badge, instead of parsing {@code promptText}.
 * {@code entityCode} is the country's ISO3 for NATIONALITY, the numeric club/competition id (as a
 * string) for CLUB/COMPETITION/TROPHY, and the position code for POSITION.
 * <p>
 * {@code answered}/{@code correct}/{@code submittedPlayerId}/{@code submittedPlayerName} only
 * ever reflect a CORRECT answer (since V27, a cell can accumulate incorrect attempts without
 * being "answered" - it stays open for a future candidate) - {@code correct} is therefore
 * {@code true} whenever {@code answered} is {@code true}, and {@code null} otherwise; it isn't
 * dropped only to keep this shape stable for clients already reading it.
 */
public record BingoCellDto(
        Long id,
        int row,
        int col,
        String category,
        String difficulty,
        int points,
        String promptText,
        String entityCode,
        String entityName,
        boolean answered,
        Boolean correct,
        Long submittedPlayerId,
        String submittedPlayerName
) {
}
