package cl.ferreteria.losmaestros.seed;

import cl.ferreteria.losmaestros.modelo.Rol;
import cl.ferreteria.losmaestros.repositorio.CategoriaRepositorio;
import cl.ferreteria.losmaestros.repositorio.ProductoRepositorio;
import cl.ferreteria.losmaestros.repositorio.UsuarioRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class CargadorDatosInicialesTest {

    @Autowired
    private ProductoRepositorio productoRepositorio;

    @Autowired
    private CategoriaRepositorio categoriaRepositorio;

    @Autowired
    private UsuarioRepositorio usuarioRepositorio;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void cargaCatalogoCategoriasYUsuariosDemoConContrasenasCifradas() {
        assertEquals(85, productoRepositorio.count());
        assertEquals(9, categoriaRepositorio.count());
        assertEquals(2, usuarioRepositorio.count());

        var admin = usuarioRepositorio.findByEmail("admin@ferreteria.local").orElseThrow();
        var cliente = usuarioRepositorio.findByEmail("cliente@ferreteria.local").orElseThrow();
        assertEquals(Rol.ADMIN, admin.getRol());
        assertEquals(Rol.CLIENTE, cliente.getRol());
        assertTrue(passwordEncoder.matches("Admin123!", admin.getPasswordHash()));
        assertTrue(passwordEncoder.matches("Cliente123!", cliente.getPasswordHash()));
        assertNotEquals("Admin123!", admin.getPasswordHash());
    }
}
