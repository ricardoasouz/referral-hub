package io.github.ricardoasouz.referralhub.web;

import java.util.List;

/** Business-rule validation failed outside Spring's automatic @Valid handling. Mapped to HTTP 400. */
public class RequestValidationException extends RuntimeException {

    private final List<ApiError> errors;

    public RequestValidationException(String message, List<ApiError> errors) {
        super(message);
        this.errors = List.copyOf(errors);
    }

    public List<ApiError> errors() {
        return errors;
    }
}
