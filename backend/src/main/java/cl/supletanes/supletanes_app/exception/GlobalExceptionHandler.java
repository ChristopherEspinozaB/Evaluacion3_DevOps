package cl.supletanes.supletanes_app.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private Map<String, Object> baseErrorBody(HttpStatus status, String message, HttpServletRequest request, Exception ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        if (ex != null) {
            body.put("exception", ex.getClass().getSimpleName());
        }
        body.put("path", request.getRequestURI());
        body.put("method", request.getMethod());
        body.put("timestamp", Instant.now().toString());
        return body;
    }

    @ExceptionHandler({CannotCreateTransactionException.class, DataAccessException.class})
    public ResponseEntity<Object> handleDatabaseDown(Exception ex, HttpServletRequest request) {
        Map<String, Object> body = baseErrorBody(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Base de datos no disponible",
                request,
                ex
        );
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleValidationError(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(err ->
                errors.put(err.getField(), err.getDefaultMessage() != null ? err.getDefaultMessage() : "Valor inválido")
        );

        Map<String, Object> body = baseErrorBody(
                HttpStatus.BAD_REQUEST,
                "Error de validación en los datos de entrada",
                request,
                null
        );
        body.put("errors", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        Map<String, Object> body = baseErrorBody(
                HttpStatus.BAD_REQUEST,
                "Tipo de parámetro inválido",
                request,
                null
        );
        body.put("parameter", ex.getName());
        body.put("expectedType", ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "desconocido");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Argumento inválido";
        Map<String, Object> body = baseErrorBody(
                HttpStatus.BAD_REQUEST,
                message,
                request,
                null
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedError(Exception ex, HttpServletRequest request) {
        Map<String, Object> body = baseErrorBody(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno no controlado",
                request,
                ex
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}