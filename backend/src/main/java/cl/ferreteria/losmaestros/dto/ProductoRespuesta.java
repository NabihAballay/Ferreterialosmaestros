package cl.ferreteria.losmaestros.dto;

import cl.ferreteria.losmaestros.modelo.Producto;
import java.math.BigDecimal;

public record ProductoRespuesta(
        Long id,
        String codigo,
        String nombre,
        String marca,
        String unidad,
        BigDecimal precioCompra,
        BigDecimal precio,
        int stock,
        int stockMinimo,
        boolean oferta,
        String imagen,
        Long categoriaId,
        String categoria,
        String subcategoria) {

    public static ProductoRespuesta desde(Producto producto) {
        return new ProductoRespuesta(
                producto.getId(),
                producto.getCodigo(),
                producto.getNombre(),
                producto.getMarca(),
                producto.getUnidad(),
                producto.getPrecioCompra(),
                producto.getPrecio(),
                producto.getStock(),
                producto.getStockMinimo(),
                producto.isOferta(),
                producto.getImagen(),
                producto.getCategoria().getId(),
                producto.getCategoria().getNombre(),
                producto.getSubcategoria());
    }
}
