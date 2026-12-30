package com.awd.feedback.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // MS5 repond 404 : MS6 renvoie un 404 propre
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, String>> handleNotFound(FeignException.NotFound ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(
                        "error", "Ressource distante introuvable",
                        "detail", ex.contentUTF8()));
    }

    // Aucune instance disponible dans le load balancer (MS5 arrete et retire d'Eureka) : 503
    @ExceptionHandler(FeignException.ServiceUnavailable.class)
    public ResponseEntity<Map<String, String>> handleServiceUnavailable(FeignException.ServiceUnavailable ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "Service distant indisponible",
                        "detail", String.valueOf(ex.getMessage())));
    }

    // MS5 arrete mais encore present dans le cache, ou timeout : connexion refusee, 503
    @ExceptionHandler(RetryableException.class)
    public ResponseEntity<Map<String, String>> handleUnavailable(RetryableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "Service distant indisponible",
                        "detail", String.valueOf(ex.getMessage())));
    }

    // Reponse JSON illisible pour le DTO : 502 Bad Gateway
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, String>> handleDecode(DecodeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of(
                        "error", "Reponse distante illisible",
                        "detail", String.valueOf(ex.getMessage())));
    }

    // Toute autre erreur de MS5 (401, 403, 500...) : MS5 a repondu, mais pas comme attendu : 502
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, String>> handleOtherFeign(FeignException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of(
                        "error", "Reponse inattendue du service distant",
                        "detail", "statut distant " + ex.status()));
    }
}