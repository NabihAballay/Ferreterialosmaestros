package cl.ferreteria.losmaestros.servicio;

import cl.ferreteria.losmaestros.modelo.Rol;
import cl.ferreteria.losmaestros.modelo.Usuario;
import cl.ferreteria.losmaestros.repositorio.UsuarioRepositorio;
import jakarta.persistence.EntityNotFoundException;
import java.util.Locale;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioServicio {

    private final UsuarioRepositorio usuarioRepositorio;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Usuario registrarCliente(String nombre, String email, String contrasena) {
        String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);
        if (usuarioRepositorio.existsByEmail(emailNormalizado)) {
            throw new IllegalStateException("Ya existe un usuario con ese correo.");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre.trim());
        usuario.setEmail(emailNormalizado);
        usuario.setPasswordHash(passwordEncoder.encode(contrasena));
        usuario.setRol(Rol.CLIENTE);
        return usuarioRepositorio.save(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorId(Long id) {
        return usuarioRepositorio.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el usuario solicitado."));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarioRepositorio.findAllByOrderByNombreAsc();
    }
}
