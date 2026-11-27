package cl.ferreteria.losmaestros.dto;

import cl.ferreteria.losmaestros.modelo.Categoria;

public record CategoriaRespuesta(Long id, String nombre) {

    public static CategoriaRespuesta desde(Categoria categoria) {
        return new CategoriaRespuesta(categoria.getId(), categoria.getNombre());
    }
}
