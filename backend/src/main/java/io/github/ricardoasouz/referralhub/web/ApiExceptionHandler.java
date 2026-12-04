package io.github.ricardoasouz.referralhub.web;

import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import io.github.ricardoasouz.referralhub.referral.InvalidTransitionException;
import io.github.ricardoasouz.referralhub.referral.ReferralNotFoundException;
import io.github.ricardoasouz.referralhub.referral.StaleReferralException;
import io.github.ricardoasouz.referralhub.referral.xml.XmlMessageException;
import io.github.ricardoasouz.referralhub.report.ReportFailedException;
import io.github.ricardoasouz.referralhub.report.ReportNotFoundException;

/**
 * Turns exceptions into RFC 9457 Problem Details. Each problem has a stable {@code type} URI that
 * clients (and the Angular UI) can switch on, plus an {@code errors} list where there is one.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final String PROBLEM_BASE = "https://referral-hub.example/problems/";

    @ExceptionHandler(ReferralNotFoundException.class)
    ProblemDetail handleNotFound(ReferralNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "not-found", "Referral not found", ex.getMessage());
    }

    @ExceptionHandler(ReportNotFoundException.class)
    ProblemDetail handleReportNotFound(ReportNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "report-not-found", "Report not found", ex.getMessage());
    }

    @ExceptionHandler(InvalidTransitionException.class)
    ProblemDetail handleInvalidTransition(InvalidTransitionException ex) {
        return problem(HttpStatus.CONFLICT, "invalid-transition", "Action not allowed in the current status",
                ex.getMessage());
    }

    @ExceptionHandler(StaleReferralException.class)
    ProblemDetail handleStale(StaleReferralException ex) {
        return problem(HttpStatus.CONFLICT, "stale-version", "Referral was changed by someone else", ex.getMessage());
    }

    /** Two requests passed the version check at the same moment; the database caught the second one. */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail handleConcurrentUpdate(ObjectOptimisticLockingFailureException ex) {
        return problem(HttpStatus.CONFLICT, "stale-version", "Referral was changed by someone else",
                "The referral was updated at the same time by another request. Reload and try again.");
    }

    /** For example, the same message id arriving twice at the same moment: a retry will get the replay. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleIntegrityViolation(DataIntegrityViolationException ex) {
        log.warn("Integrity violation: {}", ex.getMostSpecificCause().getMessage());
        return problem(HttpStatus.CONFLICT, "conflict", "Conflicting request",
                "The request conflicts with data that is being written at the same time. Retry the request.");
    }

    @ExceptionHandler(XmlMessageException.class)
    ProblemDetail handleXml(XmlMessageException ex) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "invalid-xml", "XML message rejected", ex.getMessage());
        problem.setProperty("errors", ex.errors());
        return problem;
    }

    @ExceptionHandler(RequestValidationException.class)
    ProblemDetail handleValidation(RequestValidationException ex) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation", "Validation failed", ex.getMessage());
        problem.setProperty("errors", ex.errors());
        return problem;
    }

    @ExceptionHandler(ReportFailedException.class)
    ProblemDetail handleReportFailed(ReportFailedException ex) {
        log.error("Report failed: {}", ex.getMessage());
        return withCorrelationId(problem(HttpStatus.INTERNAL_SERVER_ERROR, "report-failed", "Report failed",
                ex.getMessage()));
    }

    /** Last resort: log the stack trace, but never send it to the client. */
    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unhandled error", ex);
        return withCorrelationId(problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal", "Unexpected error",
                "An unexpected error occurred. Quote the correlation id when you report it."));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail body = ex.getBody();
        body.setType(URI.create(PROBLEM_BASE + "validation"));
        body.setTitle("Validation failed");
        body.setDetail("One or more fields are invalid.");
        body.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                .map(error -> ApiError.ofField(error.getField(), error.getDefaultMessage()))
                .toList());
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    private static ProblemDetail problem(HttpStatus status, String type, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(PROBLEM_BASE + type));
        problem.setTitle(title);
        return problem;
    }

    private static ProblemDetail withCorrelationId(ProblemDetail problem) {
        problem.setProperty("correlationId", MDC.get(CorrelationIdFilter.MDC_KEY));
        return problem;
    }
}
