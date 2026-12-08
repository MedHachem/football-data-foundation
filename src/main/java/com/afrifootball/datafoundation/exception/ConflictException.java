package com.afrifootball.datafoundation.exception;

/**
 * A request is well-formed and references real entities, but conflicts with the current
 * state of a resource or a business rule (e.g. a cell already answered, a player already
 * used in a grid, a session that hasn't finished yet). Maps to 409 Conflict - generic on
 * purpose, not Bingo-specific, so any future feature with the same shape of problem can
 * reuse it rather than inventing its own.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
