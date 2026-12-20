package com.recruitment.candidateportal.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<?> handleEmailAlreadyExistsException(EmailAlreadyExistsException ex) {
        return buildErrorResponse(ex.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(CandidateNotFoundException.class)
    public ResponseEntity<?> handleCandidateNotFoundException(CandidateNotFoundException ex) {
        return buildErrorResponse(ex.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error -> {
                        errors.put(error.getField(), error.getDefaultMessage());
                    });

            return ResponseEntity.
                    status(HttpStatus.BAD_REQUEST)
                    .body(errors);
        }

        private ResponseEntity<?> buildErrorResponse(String message, HttpStatus status) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("timestamp", String.valueOf(Instant.now()));
            errorResponse.put("status", String.valueOf(status.value()));
            errorResponse.put("error", status.getReasonPhrase());
            errorResponse.put("message", message);
            return ResponseEntity.status(status).body(errorResponse);
        }
    }
