package cl.ferreteria.losmaestros.servicio;

import cl.ferreteria.losmaestros.modelo.DetallePedido;
import cl.ferreteria.losmaestros.modelo.EstadoPedido;
import cl.ferreteria.losmaestros.modelo.Pedido;
import cl.ferreteria.losmaestros.modelo.Producto;
import cl.ferreteria.losmaestros.modelo.Usuario;
import cl.ferreteria.losmaestros.repositorio.PedidoRepositorio;
import cl.ferreteria.losmaestros.repositorio.ProductoRepositorio;
import cl.ferreteria.losmaestros.repositorio.UsuarioRepositorio;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
public class PedidoServicio {

    private final UsuarioRepositorio usuarioRepositorio;
    private final ProductoRepositorio productoRepositorio;
    private final PedidoRepositorio pedidoRepositorio;

    @Transactional
    public Pedido crear(String emailCliente, @Valid @NotNull SolicitudPedido solicitud) {
        if (solicitud.tipoEntrega() == cl.ferreteria.losmaestros.modelo.TipoEntrega.DESPACHO
                && (solicitud.direccion() == null || solicitud.direccion().isBlank())) {
            throw new ReglaNegocioException("La dirección es obligatoria para el despacho.");
        }

        Usuario cliente = usuarioRepositorio.findByEmail(emailCliente)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el cliente solicitado."));
        Map<String, Integer> cantidadesPorCodigo = new TreeMap<>();
        for (SolicitudPedido.Linea linea : solicitud.productos()) {
            if (linea.cantidad() <= 0) {
                throw new ReglaNegocioException("La cantidad de cada producto debe ser mayor que cero.");
            }
            cantidadesPorCodigo.merge(linea.codigoProducto(), linea.cantidad(), Integer::sum);
        }

        List<ProductoSolicitado> productos = new ArrayList<>();
        for (Map.Entry<String, Integer> entrada : cantidadesPorCodigo.entrySet()) {
            Producto producto = productoRepositorio.bloquearPorCodigo(entrada.getKey())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "No se encontró el producto " + entrada.getKey() + "."));
            if (producto.getStock() < entrada.getValue()) {
                throw new IllegalStateException("Stock insuficiente para el producto " + producto.getCodigo() + ".");
            }
            productos.add(new ProductoSolicitado(producto, entrada.getValue()));
        }

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setNombreContacto(solicitud.nombreContacto().trim());
        pedido.setEmailContacto(solicitud.emailContacto().trim());
        pedido.setTelefonoContacto(solicitud.telefonoContacto().trim());
        pedido.setTipoEntrega(solicitud.tipoEntrega());
        pedido.setDireccion(solicitud.direccion());
        pedido.setComuna(solicitud.comuna());
        pedido.setFormaPago(solicitud.formaPago());
        pedido.setEstado(EstadoPedido.RECIBIDO);
        pedido.setFecha(LocalDateTime.now());

        BigDecimal total = BigDecimal.ZERO;
        for (ProductoSolicitado solicitado : productos) {
            Producto producto = solicitado.producto();
            int cantidad = solicitado.cantidad();
            BigDecimal subtotal = producto.getPrecio().multiply(BigDecimal.valueOf(cantidad));
            total = total.add(subtotal);

            producto.setStock(producto.getStock() - cantidad);
            productoRepositorio.save(producto);

            DetallePedido detalle = new DetallePedido();
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(producto.getPrecio());
            detalle.setSubtotal(subtotal);
            pedido.agregarDetalle(detalle);
        }
        pedido.setTotal(total);
        return pedidoRepositorio.save(pedido);
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarDeCliente(String emailCliente) {
        Usuario cliente = usuarioRepositorio.findByEmail(emailCliente)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el cliente solicitado."));
        return pedidoRepositorio.findByClienteIdOrderByFechaDesc(cliente.getId());
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarTodos() {
        return pedidoRepositorio.findAllByOrderByFechaDesc();
    }

    @Transactional(readOnly = true)
    public Pedido buscarDeCliente(Long id, String emailCliente) {
        return pedidoRepositorio.findWithDetailsByIdAndClienteEmail(id, emailCliente)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el pedido solicitado."));
    }

    @Transactional(readOnly = true)
    public Pedido buscar(Long id) {
        return pedidoRepositorio.findWithDetailsById(id)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el pedido solicitado."));
    }

    @Transactional
    public Pedido cambiarEstado(Long id, EstadoPedido estado) {
        Pedido pedido = pedidoRepositorio.findWithDetailsById(id)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el pedido solicitado."));
        pedido.setEstado(estado);
        return pedidoRepositorio.save(pedido);
    }

    private record ProductoSolicitado(Producto producto, int cantidad) {
    }
}
