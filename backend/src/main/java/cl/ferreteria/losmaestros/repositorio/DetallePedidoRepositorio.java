package cl.ferreteria.losmaestros.repositorio;

import cl.ferreteria.losmaestros.modelo.DetallePedido;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetallePedidoRepositorio extends JpaRepository<DetallePedido, Long> {
}
