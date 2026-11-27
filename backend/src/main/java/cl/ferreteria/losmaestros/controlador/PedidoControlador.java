package cl.ferreteria.losmaestros.controlador;

import cl.ferreteria.losmaestros.dto.EstadoPedidoEntrada;
import cl.ferreteria.losmaestros.dto.PedidoEntrada;
import cl.ferreteria.losmaestros.dto.PedidoRespuesta;
import cl.ferreteria.losmaestros.modelo.Pedido;
import cl.ferreteria.losmaestros.servicio.PedidoServicio;
import cl.ferreteria.losmaestros.servicio.SolicitudPedido;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
@Tag(name = "Pedidos", description = "Creación, consulta y administración de pedidos.")
@SecurityRequirement(name = "bearerAuth")
public class PedidoControlador {

    private final PedidoServicio pedidoServicio;

    @PostMapping
    @PreAuthorize("hasRole('CLIENTE')")
    @Operation(summary = "Crear pedido", description = "El usuario autenticado se asigna como cliente; el total se calcula en el servidor.")
    public ResponseEntity<PedidoRespuesta> crear(
            @Valid @RequestBody PedidoEntrada entrada,
            Principal principal) {
        Pedido pedido = pedidoServicio.crear(principal.getName(), convertir(entrada));
        return ResponseEntity.created(URI.create("/api/pedidos/" + pedido.getId()))
                .body(PedidoRespuesta.desde(pedido));
    }

    @GetMapping
    @Operation(summary = "Listar pedidos", description = "ADMIN ve todos; CLIENTE ve solo los asociados a su cuenta.")
    public List<PedidoRespuesta> listar(Authentication autenticacion) {
        List<Pedido> pedidos = autenticacion.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"))
                ? pedidoServicio.listarTodos()
                : pedidoServicio.listarDeCliente(autenticacion.getName());
        return pedidos.stream().map(PedidoRespuesta::desde).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver pedido", description = "CLIENTE solo puede ver sus pedidos; ADMIN puede ver cualquiera.")
    public PedidoRespuesta obtener(@PathVariable Long id, Authentication autenticacion) {
        Pedido pedido = autenticacion.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"))
                ? pedidoServicio.buscar(id)
                : pedidoServicio.buscarDeCliente(id, autenticacion.getName());
        return PedidoRespuesta.desde(pedido);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cambiar estado", description = "Solo ADMIN puede cambiar el estado del pedido.")
    public PedidoRespuesta cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody EstadoPedidoEntrada entrada) {
        return PedidoRespuesta.desde(pedidoServicio.cambiarEstado(id, entrada.estado()));
    }

    private SolicitudPedido convertir(PedidoEntrada entrada) {
        return new SolicitudPedido(
                entrada.nombreContacto(),
                entrada.emailContacto(),
                entrada.telefonoContacto(),
                entrada.tipoEntrega(),
                entrada.direccion(),
                entrada.comuna(),
                entrada.formaPago(),
                entrada.productos().stream()
                        .map(linea -> new SolicitudPedido.Linea(linea.codigoProducto(), linea.cantidad()))
                        .toList());
    }
}
