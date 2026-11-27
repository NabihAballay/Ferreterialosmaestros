package cl.ferreteria.losmaestros.controlador;

import cl.ferreteria.losmaestros.dto.UsuarioRespuesta;
import cl.ferreteria.losmaestros.servicio.UsuarioServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Administración de cuentas.")
@SecurityRequirement(name = "bearerAuth")
public class UsuarioControlador {

    private final UsuarioServicio usuarioServicio;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar usuarios", description = "Solo ADMIN. Nunca expone hashes de contraseña.")
    public List<UsuarioRespuesta> listar() {
        return usuarioServicio.listar().stream().map(UsuarioRespuesta::desde).toList();
    }
}
