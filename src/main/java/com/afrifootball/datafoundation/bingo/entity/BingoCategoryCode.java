package com.afrifootball.datafoundation.bingo.entity;

/**
 * Mirrors the {@code code} values seeded into {@code bingo_cell_category} (V21). Kept as a
 * Java enum - unlike {@code player_position.code}, which is just a display label, this code
 * drives genuinely different control flow in {@code BingoAnswerService} (which criterion FK
 * is populated, which {@code PlayerEligibilityService} method is called) - the kind of
 * branching an enum is worth having for.
 */
public enum BingoCategoryCode {
    CLUB,
    NATIONALITY,
    COMPETITION,
    TROPHY,
    POSITION
}
