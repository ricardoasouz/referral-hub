package io.github.ricardoasouz.referralhub.referral.xml;

import java.util.List;

import io.github.ricardoasouz.referralhub.web.ApiError;

/** The XML message was malformed, unsafe or did not match the schema. Mapped to HTTP 400. */
public class XmlMessageException extends RuntimeException {

    private final List<ApiError> errors;

    public XmlMessageException(String message, List<ApiError> errors) {
        super(message);
        this.errors = List.copyOf(errors);
    }

    public List<ApiError> errors() {
        return errors;
    }
}
