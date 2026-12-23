package com.caretrack.springboot;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Topic: Validation & Exceptions
 * Sub-topics: Bean Validation, @Valid, global exception handling
 * Reference: https://docs.spring.io/spring-framework/reference/web/webmvc.html
 * Duration: 1 Day
 */
public class ValidationAndExceptions {

    // 1. VALIDATED REQUEST DTO (Jakarta Bean Validation)
    public record IntakeRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 80, message = "Full name must be between 2 and 80 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Provide a valid email address")
            String email,

            @Min(value = 1, message = "Priority level must be at least 1")
            int priorityLevel) {
    }

    // Standard error payload returned consistently across endpoints
    public record ApiError(
            Instant timestamp,
            int status,
            String error,
            String message,
            Map<String, String> fieldErrors) {
    }

    // Custom domain exception
    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String message) {
            super(message);
        }
    }

    // 2. GLOBAL EXCEPTION HANDLER
    @RestControllerAdvice
    public static class GlobalExceptionHandler {

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
            Map<String, String> errors = new LinkedHashMap<>();
            for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
                errors.put(fieldError.getField(), fieldError.getDefaultMessage());
            }
            ApiError body = new ApiError(
                    Instant.now(),
                    HttpStatus.BAD_REQUEST.value(),
                    "Validation Failed",
                    "One or more input fields are invalid",
                    errors);
            return ResponseEntity.badRequest().body(body);
        }

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex) {
            ApiError body = new ApiError(
                    Instant.now(),
                    HttpStatus.NOT_FOUND.value(),
                    "Not Found",
                    ex.getMessage(),
                    Map.of());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiError> handleGeneric(Exception ex) {
            ApiError body = new ApiError(
                    Instant.now(),
                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                    "Internal Server Error",
                    "An unexpected error occurred",
                    Map.of());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }
    }

    // 3. CONTROLLER USING @Valid
    @RestController
    @RequestMapping("/api/v1/intake")
    public static class IntakeController {

        @PostMapping
        public ResponseEntity<IntakeRequest> submit(@Valid @RequestBody IntakeRequest request) {
            return ResponseEntity.status(HttpStatus.CREATED).body(request);
        }

        @GetMapping("/{id}")
        public ResponseEntity<String> getById(@PathVariable Long id) {
            if (id <= 0) {
                throw new ResourceNotFoundException("Intake record not found for id: " + id);
            }
            return ResponseEntity.ok("Intake record #" + id);
        }
    }
}
