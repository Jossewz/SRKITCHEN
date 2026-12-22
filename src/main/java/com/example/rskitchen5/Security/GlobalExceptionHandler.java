package com.example.rskitchen5.Security;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    public Object handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        String message = ex.getReason() != null ? ex.getReason() : status.getReasonPhrase();
        if (isApiRequest(request)) {
            return jsonError(status, message, null);
        }
        return errorView(status, tituloPorEstado(status), message);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fe.getField(), fe.getDefaultMessage());
        }
        String summary = "Datos inválidos en la solicitud.";
        if (isApiRequest(request)) {
            return jsonError(HttpStatus.BAD_REQUEST, summary, fieldErrors);
        }
        return errorView(HttpStatus.BAD_REQUEST, "Datos inválidos", summary);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Object handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Solicitud inválida.";
        if (isApiRequest(request)) {
            return jsonError(HttpStatus.BAD_REQUEST, message, null);
        }
        return errorView(HttpStatus.BAD_REQUEST, "Solicitud inválida", message);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        String message = "No tienes permisos para acceder a este recurso.";
        if (isApiRequest(request)) {
            return jsonError(HttpStatus.FORBIDDEN, message, null);
        }
        return errorView(HttpStatus.FORBIDDEN, "Acceso denegado", message);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNoResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri != null && uri.equals("/favicon.ico")) {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        }
        String message = "El recurso solicitado no existe.";
        if (isApiRequest(request)) {
            return jsonError(HttpStatus.NOT_FOUND, message, null);
        }
        return errorView(HttpStatus.NOT_FOUND, "Recurso no encontrado", message);
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Error no controlado en {} {}", request.getMethod(), request.getRequestURI(), ex);
        String message = "Ocurrió un error interno inesperado. Intenta nuevamente.";
        if (isApiRequest(request)) {
            return jsonError(HttpStatus.INTERNAL_SERVER_ERROR, message, null);
        }
        return errorView(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor", message);
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.startsWith("/api/");
    }

    private ResponseEntity<Map<String, Object>> jsonError(HttpStatus status, String message, Map<String, String> details) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", message);
        body.put("status", status.value());
        body.put("timestamp", Instant.now().toString());
        if (details != null && !details.isEmpty()) {
            body.put("details", details);
        }
        return ResponseEntity.status(status).body(body);
    }

    private ModelAndView errorView(HttpStatus status, String title, String message) {
        ModelAndView mv = new ModelAndView("error");
        mv.setStatus(status);
        mv.addObject("statusCode", status.value());
        mv.addObject("errorTitle", title);
        mv.addObject("errorMessage", message);
        return mv;
    }

    private String tituloPorEstado(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "Recurso no encontrado";
            case FORBIDDEN -> "Acceso denegado";
            case UNAUTHORIZED -> "No autorizado";
            case BAD_REQUEST -> "Solicitud inválida";
            case TOO_MANY_REQUESTS -> "Demasiados intentos";
            default -> "Error";
        };
    }
}
