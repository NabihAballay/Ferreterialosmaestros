package cl.ferreteria.losmaestros.dto;

import cl.ferreteria.losmaestros.modelo.Rol;
import cl.ferreteria.losmaestros.modelo.Usuario;

public record UsuarioRespuesta(Long id, String nombre, String email, Rol rol) {

    public static UsuarioRespuesta desde(Usuario usuario) {
        return new UsuarioRespuesta(usuario.getId(), usuario.getNombre(), usuario.getEmail(), usuario.getRol());
    }
}
