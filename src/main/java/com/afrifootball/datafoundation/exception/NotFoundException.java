package com.afrifootball.datafoundation.exception;

/** A requested entity (player, club, competition edition, ...) does not exist. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
