package cl.ferreteria.losmaestros.servicio;

import cl.ferreteria.losmaestros.dto.LoginEntrada;
import cl.ferreteria.losmaestros.dto.LoginRespuesta;
import cl.ferreteria.losmaestros.dto.RegistroEntrada;
import cl.ferreteria.losmaestros.modelo.Usuario;
import cl.ferreteria.losmaestros.repositorio.UsuarioRepositorio;
import cl.ferreteria.losmaestros.seguridad.ServicioJwt;
import jakarta.persistence.EntityNotFoundException;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AutenticacionServicio {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepositorio usuarioRepositorio;
    private final ServicioJwt servicioJwt;
    private final UsuarioServicio usuarioServicio;

    @Transactional(readOnly = true)
    public LoginRespuesta iniciarSesion(LoginEntrada entrada) {
        String email = entrada.email().trim().toLowerCase(Locale.ROOT);
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, entrada.contrasena()));
        Usuario usuario = usuarioRepositorio.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el usuario solicitado."));
        return generarRespuesta(usuario);
    }

    @Transactional
    public LoginRespuesta registrar(RegistroEntrada entrada) {
        Usuario usuario = usuarioServicio.registrarCliente(entrada.nombre(), entrada.email(), entrada.contrasena());
        return generarRespuesta(usuario);
    }

    private LoginRespuesta generarRespuesta(Usuario usuario) {
        return new LoginRespuesta(
                servicioJwt.generar(usuario.getEmail(), usuario.getRol()),
                "Bearer",
                servicioJwt.expiracionEnSegundos(),
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.getRol());
    }
}
