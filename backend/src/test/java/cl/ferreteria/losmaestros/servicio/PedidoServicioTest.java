package cl.ferreteria.losmaestros.servicio;

import cl.ferreteria.losmaestros.modelo.Producto;
import cl.ferreteria.losmaestros.modelo.Rol;
import cl.ferreteria.losmaestros.modelo.TipoEntrega;
import cl.ferreteria.losmaestros.modelo.Usuario;
import cl.ferreteria.losmaestros.repositorio.PedidoRepositorio;
import cl.ferreteria.losmaestros.repositorio.ProductoRepositorio;
import cl.ferreteria.losmaestros.repositorio.UsuarioRepositorio;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoServicioTest {

    @Mock
    private UsuarioRepositorio usuarioRepositorio;

    @Mock
    private ProductoRepositorio productoRepositorio;

    @Mock
    private PedidoRepositorio pedidoRepositorio;

    private PedidoServicio servicio;
    private Usuario cliente;
    private Producto producto;

    @BeforeEach
    void preparar() {
        servicio = new PedidoServicio(usuarioRepositorio, productoRepositorio, pedidoRepositorio);
        cliente = new Usuario();
        cliente.setId(1L);
        cliente.setRol(Rol.CLIENTE);
        producto = new Producto();
        producto.setId(2L);
        producto.setCodigo("MC001");
        producto.setPrecio(new BigDecimal("5990"));
        producto.setStock(5);

        when(usuarioRepositorio.findByEmail("cliente@ferreteria.local")).thenReturn(Optional.of(cliente));
        when(productoRepositorio.bloquearPorCodigo("MC001")).thenReturn(Optional.of(producto));
    }

    @Test
    void calculaTotalConPrecioServidorYDescuentaStock() {
        SolicitudPedido solicitud = solicitud(3);
        when(pedidoRepositorio.save(any())).thenAnswer(invocacion -> invocacion.getArgument(0));

        var pedido = servicio.crear("cliente@ferreteria.local", solicitud);

        assertEquals(new BigDecimal("17970"), pedido.getTotal());
        assertEquals(2, producto.getStock());
        assertEquals(1, pedido.getDetalles().size());
        assertEquals(new BigDecimal("5990"), pedido.getDetalles().get(0).getPrecioUnitario());
        verify(productoRepositorio).save(producto);
    }

    @Test
    void rechazaPedidoSinStockSuficienteYNoGuardaPedido() {
        SolicitudPedido solicitud = solicitud(6);

        assertThrows(IllegalStateException.class,
                () -> servicio.crear("cliente@ferreteria.local", solicitud));

        assertEquals(5, producto.getStock());
        verify(productoRepositorio, never()).save(any());
        verify(pedidoRepositorio, never()).save(any());
    }

    private SolicitudPedido solicitud(int cantidad) {
        return new SolicitudPedido(
                "Cliente Demo",
                "cliente@ferreteria.local",
                "+56 9 1234 5678",
                TipoEntrega.RETIRO,
                "",
                "La Serena",
                "transferencia",
                List.of(new SolicitudPedido.Linea("MC001", cantidad)));
    }
}
