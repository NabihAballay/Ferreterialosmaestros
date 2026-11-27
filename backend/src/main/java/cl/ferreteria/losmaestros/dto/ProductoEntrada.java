package cl.ferreteria.losmaestros.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductoEntrada(
        @NotBlank @Size(max = 30) String codigo,
        @NotBlank @Size(max = 180) String nombre,
        @NotBlank @Size(max = 100) String marca,
        @NotBlank @Size(max = 40) String unidad,
        @NotNull @DecimalMin("0.00") BigDecimal precioCompra,
        @NotNull @DecimalMin("0.00") BigDecimal precio,
        @NotNull @Min(0) Integer stock,
        @NotNull @Min(0) Integer stockMinimo,
        @NotNull Boolean oferta,
        @Size(max = 255) String imagen,
        @NotNull Long categoriaId,
        @NotBlank @Size(max = 100) String subcategoria) {
}
