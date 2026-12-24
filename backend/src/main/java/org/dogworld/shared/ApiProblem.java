package org.dogworld.shared;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * An error in the usual problem+json format, for every module. The "code" property is a fixed name that the
 * React app turns into a message in the user's language.
 */
public class ApiProblem extends ErrorResponseException {

    private ApiProblem(HttpStatus status, String code, String message) {
        super(status, ProblemDetail.forStatusAndDetail(status, message), null);
        getBody().setProperty("code", code);
    }

    public static ApiProblem notFound(String code, String message) {
        return new ApiProblem(HttpStatus.NOT_FOUND, code, message);
    }

    public static ApiProblem badRequest(String code, String message) {
        return new ApiProblem(HttpStatus.BAD_REQUEST, code, message);
    }

    public static ApiProblem forbidden(String code, String message) {
        return new ApiProblem(HttpStatus.FORBIDDEN, code, message);
    }

    public static ApiProblem conflict(String code, String message) {
        return new ApiProblem(HttpStatus.CONFLICT, code, message);
    }

    public String code() {
        return (String) getBody().getProperties().get("code");
    }
}
