package cl.ferreteria.losmaestros.dto;

import java.time.Instant;
import java.util.List;

public record ErrorRespuesta(
        Instant fecha,
        int estado,
        String error,
        String mensaje,
        String ruta,
        List<CampoError> detalles) {

    public record CampoError(String campo, String mensaje) {
    }
}
