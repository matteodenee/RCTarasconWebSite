package fr.rctarascon.platform.shared.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final URI INVALID_REQUEST_TYPE = URI.create("urn:rctarascon:problem:invalid-request");
    private static final URI RESOURCE_NOT_FOUND_TYPE = URI.create("urn:rctarascon:problem:resource-not-found");
    private static final URI BUSINESS_CONFLICT_TYPE = URI.create("urn:rctarascon:problem:business-conflict");

    @ExceptionHandler({
        MethodArgumentNotValidException.class,
        ConstraintViolationException.class,
        HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class
    })
    ResponseEntity<ApiProblem> handleInvalidRequest(Exception exception, HttpServletRequest request) {
        return problem(
                HttpStatus.BAD_REQUEST,
                INVALID_REQUEST_TYPE,
                "Invalid request",
                "The request contains invalid or unreadable data.",
                request);
    }

    @ExceptionHandler(InvalidRequestException.class)
    ResponseEntity<ApiProblem> handleInvalidDomainRequest(
            InvalidRequestException exception,
            HttpServletRequest request) {
        return problem(
                HttpStatus.BAD_REQUEST,
                INVALID_REQUEST_TYPE,
                "Invalid request",
                exception.getMessage(),
                request);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<ApiProblem> handleResourceNotFound(
            ResourceNotFoundException exception,
            HttpServletRequest request) {
        return problem(
                HttpStatus.NOT_FOUND,
                RESOURCE_NOT_FOUND_TYPE,
                "Resource not found",
                exception.getMessage(),
                request);
    }

    @ExceptionHandler(BusinessConflictException.class)
    ResponseEntity<ApiProblem> handleBusinessConflict(
            BusinessConflictException exception,
            HttpServletRequest request) {
        return problem(
                HttpStatus.CONFLICT,
                BUSINESS_CONFLICT_TYPE,
                "Business conflict",
                exception.getMessage(),
                request);
    }

    private ResponseEntity<ApiProblem> problem(
            HttpStatus status,
            URI type,
            String title,
            String detail,
            HttpServletRequest request) {
        var body = new ApiProblem(
                type,
                title,
                status.value(),
                detail,
                URI.create(request.getRequestURI()),
                Instant.now());
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }
}
