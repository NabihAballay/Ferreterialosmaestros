package cl.ferreteria.losmaestros.dto;

import cl.ferreteria.losmaestros.modelo.Rol;

public record LoginRespuesta(
        String token,
        String tipo,
        long expiraEnSegundos,
        Long usuarioId,
        String nombre,
        String email,
        Rol rol) {
}
