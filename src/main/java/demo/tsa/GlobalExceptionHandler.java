/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package demo.tsa;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final Tracer tracer;

    public GlobalExceptionHandler(Tracer tracer) {
        this.tracer = tracer;
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleException(
            Exception ex,
            HttpServletRequest request) {

        Span currentSpan = tracer.currentSpan();

        if (currentSpan != null) {
            currentSpan.error(ex);
            currentSpan.tag("error.type", ex.getClass().getName());
            currentSpan.tag("error.message", safeMessage(ex));
            currentSpan.tag("client.username", request.getHeader("x-consumer-username"));
          //  currentSpan.tag("http.path", request.getRequestURI());
          //  currentSpan.tag("http.method", request.getMethod());
        }

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "status", 501,
                        "error", "Internal Server Error",
                        "message", safeMessage(ex)
                ));
    }

    private String safeMessage(Exception ex) {
        String msg = ex.getMessage();
        return msg != null ? msg : "No exception message";
    }
}