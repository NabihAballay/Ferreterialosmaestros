package cl.ferreteria.losmaestros.controlador;

import cl.ferreteria.losmaestros.dto.LoginEntrada;
import cl.ferreteria.losmaestros.dto.LoginRespuesta;
import cl.ferreteria.losmaestros.dto.RegistroEntrada;
import cl.ferreteria.losmaestros.servicio.AutenticacionServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Registro, inicio de sesión y emisión de token JWT.")
public class AutenticacionControlador {

    private final AutenticacionServicio autenticacionServicio;

    @PostMapping("/register")
    @Operation(summary = "Registrar cliente", description = "Crea una cuenta con rol CLIENTE y devuelve su token JWT.")
    public ResponseEntity<LoginRespuesta> registrar(@Valid @RequestBody RegistroEntrada entrada) {
        return ResponseEntity.status(HttpStatus.CREATED).body(autenticacionServicio.registrar(entrada));
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Valida credenciales y devuelve un token Bearer JWT.")
    public ResponseEntity<LoginRespuesta> iniciarSesion(@Valid @RequestBody LoginEntrada entrada) {
        return ResponseEntity.ok(autenticacionServicio.iniciarSesion(entrada));
    }
}
