package tn.esprit.scheduling.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import feign.FeignException;
import feign.codec.DecodeException;

@RestControllerAdvice
public class RemoteExceptionHandler {

    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<String> handleNotFound(FeignException.NotFound e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(serviceName(e) + ": resource not found");
    }

    // Unreadable JSON
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<String> handleDecode(DecodeException e) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body("Invalid response from " + serviceName(e));
    }

    // Service stopped, absent from Eureka, or any other remote error
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<String> handleUnavailable(FeignException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(serviceName(e) + " is unavailable");
    }

    private String serviceName(FeignException e) {
        if (e.hasRequest() && e.request().requestTemplate() != null
                && e.request().requestTemplate().feignTarget() != null) {
            return e.request().requestTemplate().feignTarget().name();
        }
        return "remote service";
    }
}