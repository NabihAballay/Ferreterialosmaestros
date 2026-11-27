package cl.ferreteria.losmaestros.servicio;

import cl.ferreteria.losmaestros.modelo.Producto;
import cl.ferreteria.losmaestros.repositorio.CategoriaRepositorio;
import cl.ferreteria.losmaestros.repositorio.ProductoRepositorio;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductoServicio {

    private final ProductoRepositorio productoRepositorio;
    private final CategoriaRepositorio categoriaRepositorio;

    @Transactional(readOnly = true)
    public List<Producto> listar() {
        return productoRepositorio.buscar(null, null);
    }

    @Transactional(readOnly = true)
    public List<Producto> buscar(String categoria, String busqueda) {
        return productoRepositorio.buscar(limpiar(categoria), limpiar(busqueda));
    }

    @Transactional(readOnly = true)
    public Producto buscarPorCodigo(String codigo) {
        return productoRepositorio.findByCodigo(codigo)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el producto solicitado."));
    }

    @Transactional(readOnly = true)
    public Producto buscarPorId(Long id) {
        return productoRepositorio.buscarConCategoria(id)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el producto solicitado."));
    }

    @Transactional
    public Producto crear(Producto producto) {
        if (producto.getCategoria() == null || producto.getCategoria().getId() == null
                || !categoriaRepositorio.existsById(producto.getCategoria().getId())) {
            throw new EntityNotFoundException("La categoría del producto no existe.");
        }
        if (productoRepositorio.existsByCodigo(producto.getCodigo())) {
            throw new IllegalStateException("Ya existe un producto con ese código.");
        }
        producto.setCategoria(categoriaRepositorio.getReferenceById(producto.getCategoria().getId()));
        Producto guardado = productoRepositorio.save(producto);
        return productoRepositorio.buscarConCategoria(guardado.getId()).orElseThrow();
    }

    @Transactional
    public Producto actualizar(Long id, Producto datos) {
        Producto producto = productoRepositorio.buscarConCategoria(id)
                .orElseThrow(() -> new EntityNotFoundException("No se encontró el producto solicitado."));
        if (!producto.getCodigo().equals(datos.getCodigo())
                && productoRepositorio.existsByCodigo(datos.getCodigo())) {
            throw new IllegalStateException("Ya existe un producto con ese código.");
        }
        if (datos.getCategoria() == null || datos.getCategoria().getId() == null
                || !categoriaRepositorio.existsById(datos.getCategoria().getId())) {
            throw new EntityNotFoundException("La categoría del producto no existe.");
        }
        producto.setCodigo(datos.getCodigo());
        producto.setNombre(datos.getNombre());
        producto.setMarca(datos.getMarca());
        producto.setUnidad(datos.getUnidad());
        producto.setPrecioCompra(datos.getPrecioCompra());
        producto.setPrecio(datos.getPrecio());
        producto.setStock(datos.getStock());
        producto.setStockMinimo(datos.getStockMinimo());
        producto.setOferta(datos.isOferta());
        producto.setImagen(datos.getImagen());
        producto.setCategoria(categoriaRepositorio.getReferenceById(datos.getCategoria().getId()));
        producto.setSubcategoria(datos.getSubcategoria());
        productoRepositorio.save(producto);
        return productoRepositorio.buscarConCategoria(producto.getId()).orElseThrow();
    }

    @Transactional
    public void eliminar(Long id) {
        if (!productoRepositorio.existsById(id)) {
            throw new EntityNotFoundException("No se encontró el producto solicitado.");
        }
        productoRepositorio.deleteById(id);
    }

    private String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
