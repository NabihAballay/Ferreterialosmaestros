package cl.ferreteria.losmaestros.dto;

import cl.ferreteria.losmaestros.modelo.TipoEntrega;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PedidoEntrada(
        @NotBlank @Size(max = 120) String nombreContacto,
        @NotBlank @Email @Size(max = 180) String emailContacto,
        @NotBlank @Size(max = 30) String telefonoContacto,
        @NotNull TipoEntrega tipoEntrega,
        @Size(max = 250) String direccion,
        @Size(max = 100) String comuna,
        @NotBlank @Size(max = 40) String formaPago,
        @NotEmpty List<@Valid Linea> productos) {

    public record Linea(@NotBlank @Size(max = 30) String codigoProducto, @Positive int cantidad) {
    }
}
