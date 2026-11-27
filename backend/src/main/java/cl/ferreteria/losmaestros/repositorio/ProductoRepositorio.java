package cl.ferreteria.losmaestros.repositorio;

import cl.ferreteria.losmaestros.modelo.Producto;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ProductoRepositorio extends JpaRepository<Producto, Long> {

    Optional<Producto> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    @Query("""
            select p from Producto p
            join fetch p.categoria c
            where (:categoria is null or lower(c.nombre) = lower(:categoria))
              and (:busqueda is null
                   or lower(p.nombre) like lower(concat('%', :busqueda, '%'))
                   or lower(p.codigo) like lower(concat('%', :busqueda, '%'))
                   or lower(p.marca) like lower(concat('%', :busqueda, '%')))
            order by p.nombre
            """)
    List<Producto> buscar(@Param("categoria") String categoria, @Param("busqueda") String busqueda);

    @Query("select p from Producto p join fetch p.categoria where p.id = :id")
    Optional<Producto> buscarConCategoria(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.codigo = :codigo")
    Optional<Producto> bloquearPorCodigo(@Param("codigo") String codigo);
}
