package cl.ferreteria.losmaestros.error;

import cl.ferreteria.losmaestros.dto.ErrorRespuesta;
import cl.ferreteria.losmaestros.servicio.ReglaNegocioException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@RestControllerAdvice
public class ManejadorErroresApi {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuesta> manejarValidacion(
            MethodArgumentNotValidException excepcion,
            HttpServletRequest solicitud) {
        List<ErrorRespuesta.CampoError> detalles = excepcion.getBindingResult().getFieldErrors().stream()
                .map(this::convertirError)
                .toList();
        return respuesta(HttpStatus.BAD_REQUEST, "Revisa los campos enviados.", solicitud, detalles);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorRespuesta> manejarValidacionMetodo(
            HandlerMethodValidationException excepcion,
            HttpServletRequest solicitud) {
        return respuesta(HttpStatus.BAD_REQUEST, "Los parámetros de la solicitud no son válidos.", solicitud, List.of());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorRespuesta> manejarViolacion(
            ConstraintViolationException excepcion,
            HttpServletRequest solicitud) {
        List<ErrorRespuesta.CampoError> detalles = excepcion.getConstraintViolations().stream()
                .map(violacion -> new ErrorRespuesta.CampoError(
                        violacion.getPropertyPath().toString(), violacion.getMessage()))
                .toList();
        return respuesta(HttpStatus.BAD_REQUEST, "Revisa los parámetros enviados.", solicitud, detalles);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuesta> manejarJson(
            HttpMessageNotReadableException excepcion,
            HttpServletRequest solicitud) {
        return respuesta(HttpStatus.BAD_REQUEST, "El cuerpo JSON o uno de sus valores no es válido.", solicitud, List.of());
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorRespuesta> manejarNoEncontrado(
            EntityNotFoundException excepcion,
            HttpServletRequest solicitud) {
        return respuesta(HttpStatus.NOT_FOUND, excepcion.getMessage(), solicitud, List.of());
    }

    @ExceptionHandler({IllegalStateException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ErrorRespuesta> manejarConflicto(
            RuntimeException excepcion,
            HttpServletRequest solicitud) {
        String mensaje = excepcion instanceof IllegalStateException
                ? excepcion.getMessage()
                : "La operación entra en conflicto con datos existentes.";
        return respuesta(HttpStatus.CONFLICT, mensaje, solicitud, List.of());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorRespuesta> manejarReglaNegocio(
            ReglaNegocioException excepcion,
            HttpServletRequest solicitud) {
        return respuesta(HttpStatus.UNPROCESSABLE_ENTITY, excepcion.getMessage(), solicitud, List.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorRespuesta> manejarArgumento(
            IllegalArgumentException excepcion,
            HttpServletRequest solicitud) {
        return respuesta(HttpStatus.UNPROCESSABLE_ENTITY, excepcion.getMessage(), solicitud, List.of());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorRespuesta> manejarCredenciales(
            BadCredentialsException excepcion,
            HttpServletRequest solicitud) {
        return respuesta(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.", solicitud, List.of());
    }

    private ErrorRespuesta.CampoError convertirError(FieldError error) {
        return new ErrorRespuesta.CampoError(error.getField(), error.getDefaultMessage());
    }

    private ResponseEntity<ErrorRespuesta> respuesta(
            HttpStatus estado,
            String mensaje,
            HttpServletRequest solicitud,
            List<ErrorRespuesta.CampoError> detalles) {
        return ResponseEntity.status(estado).body(new ErrorRespuesta(
                Instant.now(),
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                solicitud.getRequestURI(),
                detalles));
    }
}
