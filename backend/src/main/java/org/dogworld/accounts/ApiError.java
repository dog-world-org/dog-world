package org.dogworld.accounts;

import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * An error in the usual problem+json format. The "code" property is a fixed name,
 * which the React app turns into a message in the user's language.
 */
class ApiError extends ErrorResponseException {

    private final HttpHeaders headers = new HttpHeaders();

    private ApiError(HttpStatus status, String code, String message) {
        super(status, ProblemDetail.forStatusAndDetail(status, message), null);
        getBody().setProperty("code", code);
    }

    static ApiError badRequest(String code, String message) {
        return new ApiError(HttpStatus.BAD_REQUEST, code, message);
    }

    static ApiError unauthorized(String code, String message) {
        return new ApiError(HttpStatus.UNAUTHORIZED, code, message);
    }

    static ApiError forbidden(String code, String message) {
        return new ApiError(HttpStatus.FORBIDDEN, code, message);
    }

    static ApiError notFound(String code, String message) {
        return new ApiError(HttpStatus.NOT_FOUND, code, message);
    }

    static ApiError tooManyRequests(Duration retryAfter) {
        ApiError error = new ApiError(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
                "Too many attempts. Please wait and try again.");
        error.headers.set(HttpHeaders.RETRY_AFTER, Long.toString(Math.max(1, retryAfter.toSeconds())));
        return error;
    }

    @Override
    public HttpHeaders getHeaders() {
        return headers;
    }
}
