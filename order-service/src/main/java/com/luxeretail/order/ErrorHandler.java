package com.luxeretail.order;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

/**
 * If the Order Service can't reach the Product or Inventory Service at all
 * (for example the container is stopped), reply "503 Service Unavailable"
 * with a clear message instead of a scary "500 Internal Server Error".
 */
@RestControllerAdvice
public class ErrorHandler {

    @ExceptionHandler(RestClientException.class)
    public ProblemDetail serviceUnavailable(RestClientException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Another service is not responding, please try again: " + e.getMessage());
    }
}
