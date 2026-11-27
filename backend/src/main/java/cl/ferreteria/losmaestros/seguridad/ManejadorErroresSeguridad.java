package cl.ferreteria.losmaestros.seguridad;

import cl.ferreteria.losmaestros.dto.ErrorRespuesta;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
public class ManejadorErroresSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public ManejadorErroresSeguridad(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest solicitud,
            HttpServletResponse respuesta,
            AuthenticationException excepcion) throws IOException {
        String mensaje = excepcion instanceof BadCredentialsException
                ? excepcion.getMessage()
                : "Se requiere un token Bearer para acceder a este recurso.";
        escribir(solicitud, respuesta, HttpStatus.UNAUTHORIZED, mensaje);
    }

    @Override
    public void handle(
            HttpServletRequest solicitud,
            HttpServletResponse respuesta,
            org.springframework.security.access.AccessDeniedException excepcion) throws IOException {
        escribir(solicitud, respuesta, HttpStatus.FORBIDDEN, "No tienes permisos para realizar esta acción.");
    }

    private void escribir(
            HttpServletRequest solicitud,
            HttpServletResponse respuesta,
            HttpStatus estado,
            String mensaje) throws IOException {
        respuesta.setStatus(estado.value());
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(respuesta.getOutputStream(), new ErrorRespuesta(
                Instant.now(),
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                solicitud.getRequestURI(),
                List.of()));
    }
}
