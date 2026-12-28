package tn.esprit.scheduling.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;

@RestControllerAdvice
public class RemoteExceptionHandler {

    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<String> handleNotFound(FeignException.NotFound e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("group-feedback-service: resource not found");
    }

    @ExceptionHandler({RetryableException.class, FeignException.ServiceUnavailable.class})
    public ResponseEntity<String> handleUnavailable(Exception e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("group-feedback-service is unavailable");
    }

    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<String> handleDecode(DecodeException e) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body("Invalid response from group-feedback-service");
    }
}
