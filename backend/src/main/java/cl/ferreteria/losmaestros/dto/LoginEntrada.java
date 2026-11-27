package cl.ferreteria.losmaestros.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginEntrada(
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(max = 100) String contrasena) {
}
