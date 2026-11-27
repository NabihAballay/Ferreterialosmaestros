package cl.ferreteria.losmaestros.dto;

import cl.ferreteria.losmaestros.modelo.DetallePedido;
import java.math.BigDecimal;

public record DetallePedidoRespuesta(
        Long productoId,
        String codigoProducto,
        String nombreProducto,
        int cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal) {

    public static DetallePedidoRespuesta desde(DetallePedido detalle) {
        return new DetallePedidoRespuesta(
                detalle.getProducto().getId(),
                detalle.getProducto().getCodigo(),
                detalle.getProducto().getNombre(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getSubtotal());
    }
}
