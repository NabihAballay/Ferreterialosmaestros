package cl.ferreteria.losmaestros.controlador;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import cl.ferreteria.losmaestros.repositorio.UsuarioRepositorio;
import cl.ferreteria.losmaestros.repositorio.ProductoRepositorio;
import cl.ferreteria.losmaestros.seguridad.ServicioJwt;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiRestTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepositorio usuarioRepositorio;

    @Autowired
    private ProductoRepositorio productoRepositorio;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.jwt.secret}")
    private String secretoJwt;

    @AfterEach
    void limpiarUsuarioDePrueba() {
        usuarioRepositorio.findByEmail("registro@ferreteria.local").ifPresent(usuarioRepositorio::delete);
    }

    @Test
    void registroCreaClienteConContrasenaCifradaYDevuelveJwt() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Cuenta de prueba","email":"registro@ferreteria.local",
                                "contrasena":"Contrasena123!","rol":"ADMIN"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.nombre").value("Cuenta de prueba"))
                .andExpect(jsonPath("$.email").value("registro@ferreteria.local"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"));

        var usuario = usuarioRepositorio.findByEmail("registro@ferreteria.local").orElseThrow();
        org.junit.jupiter.api.Assertions.assertTrue(
                passwordEncoder.matches("Contrasena123!", usuario.getPasswordHash()));
        org.junit.jupiter.api.Assertions.assertNotEquals("Contrasena123!", usuario.getPasswordHash());
    }

    @Test
    void catalogoEsPublicoYPermiteFiltrarPorCategoriaYTexto() throws Exception {
        mockMvc.perform(get("/api/productos").param("categoria", "Electricidad").param("busqueda", "cable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)));
    }

    @Test
    void crudDeProductosRequiereAdminYValidaCampos() throws Exception {
        String admin = iniciarSesion("admin@ferreteria.local", "Admin123!");
        String cliente = iniciarSesion("cliente@ferreteria.local", "Cliente123!");
        JsonNode categoria = objectMapper.readTree(mockMvc.perform(get("/api/categorias"))
                .andReturn().getResponse().getContentAsString()).get(0);
        long categoriaId = categoria.get("id").asLong();
        String producto = """
                {"codigo":"TEST-001","nombre":"Producto de prueba","marca":"Demo","unidad":"Unidad",
                "precioCompra":100,"precio":200,"stock":5,"stockMinimo":1,"oferta":false,
                "imagen":"/imagenes/test.svg","categoriaId":%d,"subcategoria":"Pruebas"}
                """.formatted(categoriaId);

        mockMvc.perform(post("/api/productos").header("Authorization", bearer(cliente))
                        .contentType(MediaType.APPLICATION_JSON).content(producto))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403));
        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON).content(producto))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401));

        MvcResult creado = mockMvc.perform(post("/api/productos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(producto))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("TEST-001"))
                .andReturn();
        long id = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/productos/{id}", id).header("Authorization", bearer(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(producto.replace("Producto de prueba", "Cambio cliente")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403));
        mockMvc.perform(delete("/api/productos/{id}", id).header("Authorization", bearer(cliente)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403));
        mockMvc.perform(put("/api/productos/{id}", id).contentType(MediaType.APPLICATION_JSON).content(producto))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401));
        mockMvc.perform(delete("/api/productos/{id}", id))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401));

        mockMvc.perform(post("/api/productos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(producto))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409));

        mockMvc.perform(put("/api/productos/{id}", id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(producto.replace("Producto de prueba", "Producto actualizado")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Producto actualizado"));

        mockMvc.perform(delete("/api/productos/{id}", id).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/productos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles", not(hasSize(0))));

        mockMvc.perform(get("/api/productos/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }

    @Test
    void clienteCreaYVeSoloSusPedidosYAdminPuedeCambiarEstado() throws Exception {
        String cliente = iniciarSesion("cliente@ferreteria.local", "Cliente123!");
        String admin = iniciarSesion("admin@ferreteria.local", "Admin123!");
        String pedido = """
                {"nombreContacto":"Cliente Demo","emailContacto":"cliente@ferreteria.local",
                "telefonoContacto":"+56 9 1234 5678","tipoEntrega":"RETIRO","direccion":"",
                "comuna":"La Serena","formaPago":"transferencia",
                "productos":[{"codigoProducto":"MC001","cantidad":2}]}
                """;
        int stockInicial = productoRepositorio.findByCodigo("MC001").orElseThrow().getStock();
        MvcResult creado = mockMvc.perform(post("/api/pedidos").header("Authorization", bearer(cliente))
                        .contentType(MediaType.APPLICATION_JSON).content(pedido))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(11980))
                .andExpect(jsonPath("$.clienteId").isNumber())
                .andReturn();
        assertEquals(stockInicial - 2, productoRepositorio.findByCodigo("MC001").orElseThrow().getStock());
        long id = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/pedidos").header("Authorization", bearer(cliente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mockMvc.perform(get("/api/pedidos").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(hasSize(0))));
        mockMvc.perform(patch("/api/pedidos/{id}/estado", id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"EN_PREPARACION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PREPARACION"));
        mockMvc.perform(patch("/api/pedidos/{id}/estado", id).header("Authorization", bearer(cliente))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENTREGADO\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/pedidos").header("Authorization", bearer(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedido.replace("\"tipoEntrega\":\"RETIRO\",\"direccion\":\"\"",
                                "\"tipoEntrega\":\"DESPACHO\",\"direccion\":\"\"")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.estado").value(422));

        int stockAntesDePedidoSinStock = productoRepositorio.findByCodigo("MC001").orElseThrow().getStock();
        mockMvc.perform(post("/api/pedidos").header("Authorization", bearer(cliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedido.replace("\"cantidad\":2", "\"cantidad\":99999")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409));
        assertEquals(stockAntesDePedidoSinStock,
                productoRepositorio.findByCodigo("MC001").orElseThrow().getStock());
    }

    @Test
    void inicioSesionDevuelveJwtYUsuariosSoloExponenCamposPublicos() throws Exception {
        String admin = iniciarSesion("admin@ferreteria.local", "Admin123!");
        mockMvc.perform(get("/api/usuarios").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401))
                .andExpect(jsonPath("$.mensaje").value(containsString("token Bearer")));
        String cliente = iniciarSesion("cliente@ferreteria.local", "Cliente123!");
        mockMvc.perform(get("/api/usuarios").header("Authorization", bearer(cliente)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403));
        mockMvc.perform(get("/api/usuarios").header("Authorization", "Bearer invalido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401))
                .andExpect(jsonPath("$.mensaje").value("El token JWT no es válido."));
        ServicioJwt jwtDePrueba = new ServicioJwt(secretoJwt, 1);
        String expirado = jwtDePrueba.generar("admin@ferreteria.local",
                cl.ferreteria.losmaestros.modelo.Rol.ADMIN);
        Thread.sleep(20);
        mockMvc.perform(get("/api/usuarios").header("Authorization", bearer(expirado)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("El token JWT ha expirado."));
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@ferreteria.local\",\"contrasena\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value(containsString("incorrectos")));
    }

    @Test
    void swaggerDeclaraBearerYCorsAceptaElOrigenDelFrontend() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/productos'].get.summary").value(notNullValue()));

        mockMvc.perform(options("/api/pedidos")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    private String iniciarSesion(String email, String contrasena) throws Exception {
        String cuerpo = objectMapper.writeValueAsString(
                java.util.Map.of("email", email, "contrasena", contrasena));
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.nombre", notNullValue()))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.rol", notNullValue()))
                .andReturn();
        return objectMapper.readTree(resultado.getResponse().getContentAsString()).get("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
