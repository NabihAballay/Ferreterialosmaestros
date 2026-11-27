package cl.ferreteria.losmaestros.controlador;

import cl.ferreteria.losmaestros.dto.ProductoEntrada;
import cl.ferreteria.losmaestros.dto.ProductoRespuesta;
import cl.ferreteria.losmaestros.modelo.Categoria;
import cl.ferreteria.losmaestros.modelo.Producto;
import cl.ferreteria.losmaestros.servicio.ProductoServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
@Tag(name = "Productos", description = "Catálogo público y administración de productos.")
public class ProductoControlador {

    private final ProductoServicio productoServicio;

    @GetMapping
    @Operation(summary = "Listar y buscar productos", description = "Búsqueda opcional por texto y nombre de categoría.")
    public List<ProductoRespuesta> listar(
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String busqueda) {
        return productoServicio.buscar(categoria, busqueda).stream().map(ProductoRespuesta::desde).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un producto", description = "Busca el producto por su identificador.")
    public ProductoRespuesta obtener(@PathVariable Long id) {
        return ProductoRespuesta.desde(productoServicio.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Crear producto", description = "Solo ADMIN. El código debe ser único.")
    public ResponseEntity<ProductoRespuesta> crear(@Valid @RequestBody ProductoEntrada entrada) {
        Producto creado = productoServicio.crear(convertir(entrada));
        return ResponseEntity.created(URI.create("/api/productos/" + creado.getId()))
                .body(ProductoRespuesta.desde(creado));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Actualizar producto", description = "Solo ADMIN.")
    public ProductoRespuesta actualizar(@PathVariable Long id, @Valid @RequestBody ProductoEntrada entrada) {
        return ProductoRespuesta.desde(productoServicio.actualizar(id, convertir(entrada)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Eliminar producto", description = "Solo ADMIN.")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        productoServicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    private Producto convertir(ProductoEntrada entrada) {
        Producto producto = new Producto();
        producto.setCodigo(entrada.codigo().trim());
        producto.setNombre(entrada.nombre().trim());
        producto.setMarca(entrada.marca().trim());
        producto.setUnidad(entrada.unidad().trim());
        producto.setPrecioCompra(entrada.precioCompra());
        producto.setPrecio(entrada.precio());
        producto.setStock(entrada.stock());
        producto.setStockMinimo(entrada.stockMinimo());
        producto.setOferta(entrada.oferta());
        producto.setImagen(entrada.imagen());
        producto.setSubcategoria(entrada.subcategoria().trim());
        Categoria categoria = new Categoria();
        categoria.setId(entrada.categoriaId());
        producto.setCategoria(categoria);
        return producto;
    }
}
