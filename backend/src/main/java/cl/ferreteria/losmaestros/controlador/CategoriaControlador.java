package cl.ferreteria.losmaestros.controlador;

import cl.ferreteria.losmaestros.dto.CategoriaRespuesta;
import cl.ferreteria.losmaestros.servicio.CategoriaServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
@Tag(name = "Categorías", description = "Listado público de categorías del catálogo.")
public class CategoriaControlador {

    private final CategoriaServicio categoriaServicio;

    @GetMapping
    @Operation(summary = "Listar categorías")
    public List<CategoriaRespuesta> listar() {
        return categoriaServicio.listar().stream().map(CategoriaRespuesta::desde).toList();
    }
}
