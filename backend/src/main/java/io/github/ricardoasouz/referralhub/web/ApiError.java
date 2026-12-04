package io.github.ricardoasouz.referralhub.web;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One problem in a rejected request: a field path for JSON validation errors, or a line and column
 * for XML schema errors. Empty parts are left out of the JSON.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String field, Integer line, Integer column, String message) {

    public static ApiError ofField(String field, String message) {
        return new ApiError(field, null, null, message);
    }

    public static ApiError atPosition(Integer line, Integer column, String message) {
        return new ApiError(null, line, column, message);
    }

    public static ApiError general(String message) {
        return new ApiError(null, null, null, message);
    }
}
