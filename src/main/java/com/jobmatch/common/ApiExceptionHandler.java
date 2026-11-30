package com.jobmatch.common;

import com.jobmatch.llm.LlmException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Every error leaves the API as RFC 9457 ProblemDetail JSON. Bean Validation errors come
 * from the parent class (400 with "detail"); our own errors add a machine-readable "reason".
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ProblemDetail> api(ApiException e) {
        return problem(e.status(), e.reason(), e.getMessage());
    }

    /** The model call failed, refused, or returned JSON that did not pass validation. */
    @ExceptionHandler(LlmException.class)
    ResponseEntity<ProblemDetail> llm(LlmException e) {
        return problem(HttpStatus.BAD_GATEWAY, "LLM_ERROR", e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> integrity(DataIntegrityViolationException e) {
        return problem(HttpStatus.CONFLICT, "CONSTRAINT", "Request violates a data constraint.");
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String reason, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setProperty("reason", reason);
        return ResponseEntity.status(status).body(pd);
    }
}
