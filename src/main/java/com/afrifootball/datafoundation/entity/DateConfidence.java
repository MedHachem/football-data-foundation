package com.afrifootball.datafoundation.entity;

/**
 * How precisely a date is known. The union of every {@code *_confidence} column's allowed
 * values across the schema; each column's own CHECK constraint restricts which subset
 * actually applies there (e.g. {@code player.date_of_birth_confidence} never uses
 * {@code ONGOING} - only {@code player_club_history.end_date_confidence} does).
 */
public enum DateConfidence {
    EXACT,
    YEAR_ONLY,
    APPROXIMATE,
    UNKNOWN,
    ONGOING
}
