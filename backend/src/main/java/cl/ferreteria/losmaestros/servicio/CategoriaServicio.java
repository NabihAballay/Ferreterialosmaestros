package cl.ferreteria.losmaestros.servicio;

import cl.ferreteria.losmaestros.modelo.Categoria;
import cl.ferreteria.losmaestros.repositorio.CategoriaRepositorio;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoriaServicio {

    private final CategoriaRepositorio categoriaRepositorio;

    @Transactional(readOnly = true)
    public List<Categoria> listar() {
        return categoriaRepositorio.findAll();
    }

    @Transactional
    public Categoria guardar(Categoria categoria) {
        return categoriaRepositorio.save(categoria);
    }

    @Transactional
    public Categoria obtenerOCrear(String nombre) {
        return categoriaRepositorio.findByNombre(nombre).orElseGet(() -> {
            Categoria categoria = new Categoria();
            categoria.setNombre(nombre);
            return categoriaRepositorio.save(categoria);
        });
    }

    @Transactional
    public void eliminar(Long id) {
        if (!categoriaRepositorio.existsById(id)) {
            throw new EntityNotFoundException("No se encontró la categoría solicitada.");
        }
        categoriaRepositorio.deleteById(id);
    }
}
