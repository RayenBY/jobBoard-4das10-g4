package com.esprit.awd.gamification.exception;

/** Requete invalide (renvoyee en 400 Bad Request). */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
