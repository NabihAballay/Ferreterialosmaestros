package cl.ferreteria.losmaestros.seed;

import cl.ferreteria.losmaestros.modelo.Categoria;
import cl.ferreteria.losmaestros.modelo.Producto;
import cl.ferreteria.losmaestros.modelo.Rol;
import cl.ferreteria.losmaestros.modelo.Usuario;
import cl.ferreteria.losmaestros.servicio.CategoriaServicio;
import cl.ferreteria.losmaestros.repositorio.CategoriaRepositorio;
import cl.ferreteria.losmaestros.repositorio.ProductoRepositorio;
import cl.ferreteria.losmaestros.repositorio.UsuarioRepositorio;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true", matchIfMissing = true)
public class CargadorDatosIniciales implements ApplicationRunner {

    private final ObjectMapper objectMapper;
    private final CategoriaServicio categoriaServicio;
    private final ProductoRepositorio productoRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin.email}")
    private String emailAdmin;

    @Value("${app.seed.admin.password}")
    private String contrasenaAdmin;

    @Value("${app.seed.cliente.email}")
    private String emailCliente;

    @Value("${app.seed.cliente.password}")
    private String contrasenaCliente;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        cargarProductos();
        crearUsuarioDemo("Administrador Demo", emailAdmin, contrasenaAdmin, Rol.ADMIN);
        crearUsuarioDemo("Cliente Demo", emailCliente, contrasenaCliente, Rol.CLIENTE);
    }

    private void cargarProductos() throws IOException {
        JsonNode productos;
        try (InputStream entrada = new ClassPathResource("data/productos-seed.json").getInputStream()) {
            productos = objectMapper.readTree(entrada);
        }
        if (!productos.isArray()) {
            throw new IllegalStateException("El archivo de seed de productos debe contener un arreglo JSON.");
        }

        for (JsonNode dato : productos) {
            String codigo = dato.required("code").asText();
            if (productoRepositorio.existsByCodigo(codigo)) {
                continue;
            }

            String nombreCategoria = dato.required("category").asText();
            Categoria categoria = categoriaServicio.obtenerOCrear(nombreCategoria);

            Producto producto = new Producto();
            producto.setCodigo(codigo);
            producto.setNombre(dato.required("name").asText());
            producto.setMarca(dato.required("brand").asText());
            producto.setUnidad(dato.required("unit").asText());
            producto.setPrecioCompra(new BigDecimal(dato.required("purchasePrice").asText()));
            producto.setPrecio(new BigDecimal(dato.required("price").asText()));
            producto.setStock(dato.required("stock").asInt());
            producto.setStockMinimo(dato.required("minStock").asInt());
            producto.setOferta(dato.required("offer").asBoolean());
            producto.setImagen(dato.required("image").asText());
            producto.setCategoria(categoria);
            producto.setSubcategoria(dato.required("subcategory").asText());
            productoRepositorio.save(producto);
        }
    }

    private void crearUsuarioDemo(String nombre, String email, String contrasena, Rol rol) {
        String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);
        if (usuarioRepositorio.existsByEmail(emailNormalizado)) {
            return;
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setEmail(emailNormalizado);
        usuario.setPasswordHash(passwordEncoder.encode(contrasena));
        usuario.setRol(rol);
        usuarioRepositorio.save(usuario);
    }
}
