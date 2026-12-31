package edu.sst.filmfestivalsubmissionportal.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import edu.sst.filmfestivalsubmissionportal.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(FilmmakerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleFilmmakerProfileNotFound(
            FilmmakerProfileNotFoundException ex, HttpServletRequest request) {
        return respond(404, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(FilmEntryNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleFilmEntryNotFound(
            FilmEntryNotFoundException ex, HttpServletRequest request) {
        return respond(404, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateFilmmakerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateFilmmakerProfileEmail(
            DuplicateFilmmakerProfileEmailException ex, HttpServletRequest request) {
        return respond(409, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            InvalidRequestException ex, HttpServletRequest request) {
        return respond(400, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return respond(400, "Request body validation failed", request, errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleParameterValidation(
            ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation -> {
            String path = violation.getPropertyPath().toString();
            String parameter = path.substring(path.lastIndexOf('.') + 1);
            errors.putIfAbsent(parameter, violation.getMessage());
        });
        return respond(400, "Parameter validation failed", request, errors);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            errors.put(mismatch.getName(), "Invalid parameter type");
        } else if (ex instanceof MissingServletRequestParameterException missing) {
            errors.put(missing.getParameterName(), "Required parameter is missing");
        } else if (ex.getCause() instanceof JsonMappingException mapping && !mapping.getPath().isEmpty()) {
            StringBuilder path = new StringBuilder();
            for (var part : mapping.getPath()) {
                if (part.getFieldName() != null) {
                    if (!path.isEmpty()) path.append('.');
                    path.append(part.getFieldName());
                } else if (part.getIndex() >= 0) {
                    path.append('[').append(part.getIndex()).append(']');
                }
            }
            if (!path.isEmpty()) errors.put(path.toString(), "Invalid value");
        }
        return respond(400, "Malformed request", request, errors);
    }

    @ExceptionHandler({HttpRequestMethodNotSupportedException.class, HttpMediaTypeNotSupportedException.class})
    public ResponseEntity<ErrorResponse> handleFrameworkHttpError(Exception ex, HttpServletRequest request) {
        return frameworkError((org.springframework.web.ErrorResponse) ex, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
        if (ex instanceof org.springframework.web.ErrorResponse framework) {
            return frameworkError(framework, request);
        }
        log.error("Unexpected error processing {}", request.getRequestURI(), ex);
        return respond(500, "Internal server error", request, Map.of());
    }

    private ResponseEntity<ErrorResponse> frameworkError(
            org.springframework.web.ErrorResponse ex, HttpServletRequest request) {
        int status = ex.getStatusCode().value();
        String message = status >= 500 ? "Internal server error" : ex.getBody().getTitle();
        return ResponseEntity.status(status).headers(ex.getHeaders())
                .body(new ErrorResponse(status, message, request.getRequestURI(), Map.of()));
    }

    private ResponseEntity<ErrorResponse> respond(int status, String message, HttpServletRequest request,
                                                   Map<String, String> errors) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(status, message, request.getRequestURI(), errors));
    }
}
