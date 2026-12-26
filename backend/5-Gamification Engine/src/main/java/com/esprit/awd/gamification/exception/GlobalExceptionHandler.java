package com.esprit.awd.gamification.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> notFound(NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> conflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    /** Contrainte d'unicite violee en base (ex. meme eventId traite deux fois en parallele). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integrity(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "Conflit : cette donnee existe deja (contrainte d'unicite)"));
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<Map<String, String>> badRequest(InvalidRequestException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + " : " + e.getDefaultMessage())
                .findFirst()
                .orElse("Requete invalide");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    /** Corps JSON illisible ou valeur d'enumeration inconnue (ex. actionType invalide). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> unreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", "Corps de requete invalide ou valeur inconnue"));
    }

    // ---- Communication synchrone avec les autres microservices (OpenFeign) ----

    /** Le service distant a repondu 404 (ex. profil inconnu dans user-service). */
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, String>> remoteNotFound(FeignException.NotFound ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "Ressource introuvable dans le microservice distant"));
    }

    /** Service arrete (connexion refusee) : 503. */
    @ExceptionHandler(RetryableException.class)
    public ResponseEntity<Map<String, String>> remoteUnavailable(RetryableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "Microservice distant indisponible"));
    }

    /** Reponse du service distant illisible pour le DTO : 502. */
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, String>> remoteUnreadable(DecodeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", "Reponse illisible du microservice distant"));
    }

    /** Autres erreurs Feign : 503 si absent d'Eureka (aucune instance), sinon 502. */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, String>> remoteError(FeignException ex) {
        if (ex.status() == 503) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Microservice distant indisponible"));
        }
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", "Erreur du microservice distant (statut " + ex.status() + ")"));
    }
}
