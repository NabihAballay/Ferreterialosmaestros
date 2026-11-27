package cl.ferreteria.losmaestros.dto;

import cl.ferreteria.losmaestros.modelo.EstadoPedido;
import jakarta.validation.constraints.NotNull;

public record EstadoPedidoEntrada(@NotNull EstadoPedido estado) {
}
