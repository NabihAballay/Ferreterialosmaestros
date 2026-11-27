package cl.ferreteria.losmaestros.dto;

import cl.ferreteria.losmaestros.modelo.EstadoPedido;
import cl.ferreteria.losmaestros.modelo.Pedido;
import cl.ferreteria.losmaestros.modelo.TipoEntrega;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PedidoRespuesta(
        Long id,
        Long clienteId,
        String emailCliente,
        String nombreContacto,
        String emailContacto,
        String telefonoContacto,
        TipoEntrega tipoEntrega,
        String direccion,
        String comuna,
        String formaPago,
        EstadoPedido estado,
        BigDecimal total,
        LocalDateTime fecha,
        List<DetallePedidoRespuesta> productos) {

    public static PedidoRespuesta desde(Pedido pedido) {
        return new PedidoRespuesta(
                pedido.getId(),
                pedido.getCliente().getId(),
                pedido.getCliente().getEmail(),
                pedido.getNombreContacto(),
                pedido.getEmailContacto(),
                pedido.getTelefonoContacto(),
                pedido.getTipoEntrega(),
                pedido.getDireccion(),
                pedido.getComuna(),
                pedido.getFormaPago(),
                pedido.getEstado(),
                pedido.getTotal(),
                pedido.getFecha(),
                pedido.getDetalles().stream().map(DetallePedidoRespuesta::desde).toList());
    }
}
