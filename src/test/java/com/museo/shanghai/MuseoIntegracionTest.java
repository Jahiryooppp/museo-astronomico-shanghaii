package com.museo.shanghai;

import com.museo.shanghai.entity.*;
import com.museo.shanghai.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/museo_pruebas}",
        "spring.datasource.username=${TEST_DB_USER:museo}",
        "spring.datasource.password=${TEST_DB_PASSWORD:}",
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=file:database/museo_shanghai.sql,file:database/migracion_imagenes.sql",
        "MUSEO_ADMIN_EMAIL=", "MUSEO_ADMIN_PASSWORD=", "MUSEO_EMPLEADO_EMAIL=", "MUSEO_EMPLEADO_PASSWORD="
})
class MuseoIntegracionTest {
    private static final String ADMIN = "admin@example.test";
    private static final String EMPLEADO = "empleado@example.test";
    private static final String CLIENTE = "cliente@example.test";
    private static final String OTRO = "otro@example.test";
    private static final String PASSWORD = "Prueba2026!";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired Usuarios usuarios;
    @Autowired Roles roles;
    @Autowired Exposiciones exposiciones;
    @Autowired Compras compras;
    @Autowired Eventos eventos;
    @Autowired PasswordEncoder cifrado;

    @BeforeEach
    void preparar() {
        String base = jdbc.queryForObject("select current_database()", String.class);
        assertThat(base).as("Las pruebas requieren una base dedicada").endsWith("_pruebas");
        jdbc.execute("TRUNCATE bitacora, detalle_compra, compras, aprobaciones, usuarios RESTART IDENTITY");
        jdbc.update("DELETE FROM exposicion_imagenes WHERE exposicion_id IN (SELECT id FROM exposiciones WHERE nombre LIKE 'Prueba %')");
        jdbc.update("DELETE FROM exposiciones WHERE nombre LIKE 'Prueba %'");
        cuenta(ADMIN, CodigoRol.ADMINISTRADOR);
        cuenta(EMPLEADO, CodigoRol.EMPLEADO);
        cuenta(CLIENTE, CodigoRol.CLIENTE);
        cuenta(OTRO, CodigoRol.CLIENTE);
    }

    @Test
    void paginasPublicasYRecursos() throws Exception {
        for (String ruta : new String[]{"/", "/museo", "/exposiciones", "/login", "/registro"}) {
            mvc.perform(get(ruta)).andExpect(status().isOk()).andExpect(content().string(containsString("</main>")));
        }
        mvc.perform(get("/exposiciones/{id}", exposicionInicial()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Volver al catálogo")));
        mvc.perform(get("/vendor/bootstrap/bootstrap.min.css")).andExpect(status().isOk());
        mvc.perform(get("/img/museo.webp")).andExpect(status().isOk());
    }

    @Test
    void registraValidaCorreoPasswordConfirmacionYDuplicados() throws Exception {
        mvc.perform(registro("sin-arroba", PASSWORD, PASSWORD)).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registro", "correo"));
        mvc.perform(registro("nueva@example.test", "corta", "corta")).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registro", "password"));
        mvc.perform(registro("nueva@example.test", PASSWORD, "NoCoincide!")).andExpect(status().isOk())
                .andExpect(model().attributeHasErrors("registro"));
        mvc.perform(registro("CLIENTE@example.test", PASSWORD, PASSWORD)).andExpect(status().isOk())
                .andExpect(model().attributeHasErrors("registro"));
        mvc.perform(registro("Nueva@example.test", PASSWORD, PASSWORD)).andExpect(redirectedUrl("/login"));
        Usuario nueva = usuarios.findByCorreo("nueva@example.test").orElseThrow();
        assertThat(nueva.rol.codigo).isEqualTo(CodigoRol.CLIENTE);
        assertThat(nueva.passwordHash).startsWith("$2").isNotEqualTo(PASSWORD);
        assertThat(cifrado.matches(PASSWORD, nueva.passwordHash)).isTrue();
        assertThat(eventos.findAll()).anyMatch(e -> e.accion.equals("REGISTRO") && e.identificador.equals(nueva.id));
    }

    @Test
    void requiereAprobacionYRegistraAprobacionYRechazo() throws Exception {
        String nueva = "nueva@example.test";
        String rechazada = "rechazada@example.test";
        mvc.perform(registro(nueva, PASSWORD, PASSWORD)).andExpect(redirectedUrl("/login"));
        mvc.perform(registro(rechazada, PASSWORD, PASSWORD)).andExpect(redirectedUrl("/login"));
        loginFallido(nueva, PASSWORD);
        MockHttpSession admin = login(ADMIN, PASSWORD);
        mvc.perform(get("/admin/aprobaciones").session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString(nueva)));
        mvc.perform(get("/admin/usuarios?estado=PENDIENTE&bloqueado=false&q=nueva").session(admin))
                .andExpect(status().isOk()).andExpect(content().string(containsString(nueva)))
                .andExpect(content().string(not(containsString(rechazada))));
        decidir(admin, nueva, EstadoAprobacion.APROBADO);
        decidir(admin, rechazada, EstadoAprobacion.RECHAZADO);
        mvc.perform(get("/admin/aprobaciones?estado=APROBADO").session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString(nueva)));
        mvc.perform(get("/admin/usuarios?estado=RECHAZADO").session(admin))
                .andExpect(status().isOk()).andExpect(content().string(containsString(rechazada)))
                .andExpect(content().string(not(containsString(nueva))));
        login(nueva, PASSWORD);
        loginFallido(rechazada, PASSWORD);
        assertThat(eventos.findAll()).extracting(e -> e.accion)
                .contains("APROBADO", "RECHAZADO", "LOGIN_EXITOSO", "LOGIN_FALLIDO");
    }

    @Test
    void autenticaRedirigeYRestringePorRolYCsrf() throws Exception {
        MockHttpSession admin = login("ADMIN@example.test", PASSWORD);
        MockHttpSession empleado = login(EMPLEADO, PASSWORD);
        MockHttpSession cliente = login(CLIENTE, PASSWORD);
        mvc.perform(get("/panel").session(admin)).andExpect(redirectedUrl("/admin"));
        mvc.perform(get("/panel").session(empleado)).andExpect(redirectedUrl("/empleado"));
        mvc.perform(get("/panel").session(cliente)).andExpect(redirectedUrl("/cliente"));
        mvc.perform(get("/admin").session(admin)).andExpect(status().isOk());
        mvc.perform(get("/empleado").session(empleado)).andExpect(status().isOk());
        mvc.perform(get("/cliente").session(cliente)).andExpect(status().isOk());
        mvc.perform(get("/cliente/perfil").session(cliente)).andExpect(status().isOk());
        mvc.perform(get("/admin").session(cliente)).andExpect(status().isForbidden());
        mvc.perform(get("/cliente").session(empleado)).andExpect(status().isForbidden());
        mvc.perform(get("/empleado").session(admin)).andExpect(status().isForbidden());
        mvc.perform(post("/empleado/exposiciones/nueva").session(empleado)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(cliente).with(csrf())).andExpect(redirectedUrl("/login?salida"));
        assertThat(eventos.findAll()).anyMatch(e -> e.accion.equals("CIERRE_SESION") && e.responsable.equals(CLIENTE));

    }

    @Test
    void administraUsuariosYRevocaSesionesBloqueadas() throws Exception {
        MockHttpSession admin = login(ADMIN, PASSWORD);
        MockHttpSession cliente = login(CLIENTE, PASSWORD);
        long id = usuarios.findByCorreo(CLIENTE).orElseThrow().id;
        mvc.perform(get("/admin/usuarios?bloqueado=false&q=cliente").session(admin)).andExpect(status().isOk());
        mvc.perform(get("/admin/usuarios/nuevo").session(admin)).andExpect(status().isOk());
        mvc.perform(get("/admin/usuarios/{id}/editar", id).session(admin)).andExpect(status().isOk());
        mvc.perform(post("/admin/usuarios/nuevo").session(admin).with(csrf()).param("nombre", "Nueva cuenta")
                .param("correo", "altas@example.test").param("rol", "EMPLEADO").param("password", PASSWORD))
                .andExpect(redirectedUrl("/admin/usuarios"));
        mvc.perform(post("/admin/usuarios/{id}/editar", id).session(admin).with(csrf()).param("nombre", "Cliente editado")
                .param("correo", CLIENTE).param("rol", "CLIENTE")).andExpect(redirectedUrl("/admin/usuarios"));
        assertThat(usuarios.findById(id).orElseThrow().nombre).isEqualTo("Cliente editado");
        bloquear(admin, id, true);
        loginFallido(CLIENTE, PASSWORD);
        mvc.perform(get("/cliente").session(cliente)).andExpect(redirectedUrl("/login?revocada"));
        bloquear(admin, id, false);
        login(CLIENTE, PASSWORD);
        mvc.perform(get("/admin/bitacora?accion=BLOQUEO&usuario=admin").session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Cuenta bloqueada")));
        assertThat(eventos.findAll()).extracting(e -> e.accion).contains("BLOQUEO", "DESBLOQUEO");
    }

    @Test
    void empleadoCreaConsultaEditaYArchiva() throws Exception {
        MockHttpSession empleado = login(EMPLEADO, PASSWORD);
        mvc.perform(get("/empleado/exposiciones/nueva").session(empleado)).andExpect(status().isOk());
        mvc.perform(exposicion(multipart("/empleado/exposiciones/nueva").file(archivo("jpg", imagen("jpg"))), empleado, "Prueba Nebulosa")
                .param("disponible", "true")).andExpect(redirectedUrl("/empleado/exposiciones"));
        long id = exposiciones.findAll().stream().filter(e -> e.nombre.equals("Prueba Nebulosa")).findFirst().orElseThrow().id;
        mvc.perform(get("/empleado/exposiciones?disponible=true&q=Nebulosa&categoria=Universo").session(empleado))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Prueba Nebulosa")));
        mvc.perform(get("/empleado/exposiciones/{id}", id).session(empleado)).andExpect(status().isOk());
        mvc.perform(get("/empleado/exposiciones/{id}/editar", id).session(empleado)).andExpect(status().isOk());
        mvc.perform(exposicion(multipart("/empleado/exposiciones/{id}/editar", id), empleado, "Prueba Órbita")
                .param("_disponible", "on")).andExpect(redirectedUrl("/empleado/exposiciones"));
        assertThat(exposiciones.findById(id).orElseThrow().disponible).isFalse();
        comprobarImagen(get("/empleado/exposiciones/{id}/imagen", id).session(empleado), "image/jpeg", imagen("jpg"));
        mvc.perform(get("/exposiciones/{id}/imagen", id)).andExpect(status().isNotFound());
        byte[] png = imagen("png");
        mvc.perform(exposicion(multipart("/empleado/exposiciones/{id}/editar", id).file(archivo("png", png)),
                empleado, "Prueba Órbita").param("disponible", "true")).andExpect(redirectedUrl("/empleado/exposiciones"));
        comprobarImagen(get("/exposiciones/{id}/imagen", id), "image/png", png);
        mvc.perform(post("/empleado/exposiciones/{id}/eliminar", id).session(empleado).with(csrf()))
                .andExpect(redirectedUrl("/empleado/exposiciones"));
        assertThat(exposiciones.findById(id).orElseThrow().eliminada).isTrue();
        mvc.perform(get("/exposiciones/{id}/imagen", id)).andExpect(status().isNotFound());
        mvc.perform(get("/empleado/exposiciones/{id}", id).session(empleado)).andExpect(status().isNotFound());
        assertThat(eventos.findAll()).extracting(e -> e.accion)
                .contains("CREAR_EXPOSICION", "EDITAR_EXPOSICION", "ELIMINAR_EXPOSICION");
    }

    @Test
    void compraCalculaEnServidorEvitaDuplicadosYProtegeHistorial() throws Exception {
        MockHttpSession cliente = login(CLIENTE, PASSWORD);
        long id = exposicionInicial();
        mvc.perform(get("/cliente/comprar/{id}", id).session(cliente)).andExpect(status().isOk());
        mvc.perform(post("/cliente/comprar/{id}/resumen", id).session(cliente).with(csrf()).param("cantidad", "21"))
                .andExpect(status().isOk()).andExpect(model().attributeHasErrors("cantidad"));
        mvc.perform(post("/cliente/comprar/{id}/resumen", id).session(cliente).with(csrf()).param("cantidad", "2"))
                .andExpect(redirectedUrl("/cliente/confirmar"));
        String html = mvc.perform(get("/cliente/confirmar").session(cliente)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var referencia = Pattern.compile("name=\"referencia\"\\s+value=\"([0-9a-f-]+)\"").matcher(html);
        assertThat(referencia.find()).isTrue();
        String token = referencia.group(1);
        String ruta = mvc.perform(post("/cliente/confirmar").session(cliente).with(csrf())
                        .param("referencia", token).param("total", "0.01"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        mvc.perform(post("/cliente/confirmar").session(cliente).with(csrf()).param("referencia", token))
                .andExpect(redirectedUrl(ruta));
        mvc.perform(get("/cliente/confirmar").session(cliente)).andExpect(redirectedUrl(ruta));
        mvc.perform(post("/cliente/comprar/{id}/resumen", id).session(cliente).with(csrf()).param("cantidad", "1"))
                .andExpect(redirectedUrl("/cliente/confirmar"));
        mvc.perform(post("/cliente/confirmar").session(cliente).with(csrf()).param("referencia", token))
                .andExpect(redirectedUrl(ruta));
        mvc.perform(post("/cliente/confirmar").session(login(OTRO, PASSWORD)).with(csrf()).param("referencia", token))
                .andExpect(redirectedUrl("/exposiciones"));
        assertThat(compras.findAll()).singleElement().satisfies(c -> {
            assertThat(c.total).isEqualByComparingTo(exposiciones.findById(id).orElseThrow().precio.multiply(java.math.BigDecimal.TWO));
            assertThat(c.usuario.correo).isEqualTo(CLIENTE);
        });
        mvc.perform(get("/cliente/historial").session(cliente)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Compra #")));
        mvc.perform(get(ruta).session(cliente)).andExpect(status().isOk()).andExpect(content().string(containsString("Cantidad")));
        mvc.perform(get(ruta).session(login(OTRO, PASSWORD))).andExpect(status().isNotFound());
        String hoy = LocalDate.now(ZoneId.of("America/Guayaquil")).toString();
        MockHttpSession empleado = login(EMPLEADO, PASSWORD);
        mvc.perform(get("/empleado/compras").param("desde", hoy).param("hasta", hoy).session(empleado))
                .andExpect(status().isOk()).andExpect(content().string(containsString(CLIENTE)));
        long compra = compras.findAll().getFirst().id;
        mvc.perform(get("/empleado/compras/{id}", compra).session(empleado))
                .andExpect(status().isOk()).andExpect(content().string(containsString(CLIENTE)))
                .andExpect(content().string(containsString("Precio unitario")));
        mvc.perform(get("/empleado/compras/{id}", compra).session(cliente)).andExpect(status().isForbidden());
        assertThat(eventos.findAll().stream().filter(e -> e.accion.equals("COMPRA"))).hasSize(1);
    }

    @Test
    void cambiaPasswordYCierraSesion() throws Exception {
        MockHttpSession cliente = login(CLIENTE, PASSWORD);
        mvc.perform(get("/cliente/cambiar-password").session(cliente)).andExpect(status().isOk());
        mvc.perform(post("/cliente/cambiar-password").session(cliente).with(csrf())
                .param("actual", "Equivocada2026").param("nueva", "Nueva2026!").param("confirmacion", "Nueva2026!"))
                .andExpect(status().isOk()).andExpect(model().attributeHasErrors("cambioPassword"));
        mvc.perform(post("/cliente/cambiar-password").session(cliente).with(csrf())
                .param("actual", PASSWORD).param("nueva", "Nueva2026!").param("confirmacion", "Nueva2026!"))
                .andExpect(redirectedUrl("/login"));
        assertThat(cliente.isInvalid()).isTrue();
        loginFallido(CLIENTE, PASSWORD);
        login(CLIENTE, "Nueva2026!");
        assertThat(eventos.findAll()).anyMatch(e -> e.accion.equals("CAMBIO_PASSWORD"));
    }

    @Test
    void guardaYRecuperaPngYWebpDesdePostgresql() throws Exception {
        var empleado = login(EMPLEADO, PASSWORD);
        for (String formato : new String[]{"png", "webp"}) {
            byte[] contenido = imagen(formato);
            String nombre = "Prueba " + formato;
            mvc.perform(exposicion(multipart("/empleado/exposiciones/nueva").file(archivo(formato, contenido)),
                    empleado, nombre).param("disponible", "true")).andExpect(redirectedUrl("/empleado/exposiciones"));
            long id = exposiciones.findAll().stream().filter(e -> e.nombre.equals(nombre)).findFirst().orElseThrow().id;
            assertThat(jdbc.queryForObject("SELECT imagen_datos FROM exposicion_imagenes WHERE exposicion_id = ?",
                    byte[].class, id)).isEqualTo(contenido);
            comprobarImagen(get("/exposiciones/{id}/imagen", id), "image/" + formato, contenido);
            mvc.perform(get("/exposiciones/{id}", id)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("/exposiciones/" + id + "/imagen")));
        }
        long anterior = exposicionInicial();
        comprobarImagen(get("/exposiciones/{id}/imagen", anterior), "image/webp", imagen("webp"));
    }

    @Test
    void rechazaArchivosInvalidosSinCrearExposicionesNiAuditoria() throws Exception {
        var empleado = login(EMPLEADO, PASSWORD);
        long total = exposiciones.count();
        var sinArchivo = multipart("/empleado/exposiciones/nueva");
        mvc.perform(exposicion(sinArchivo, empleado, "Prueba sin imagen"))
                .andExpect(model().attributeHasErrors("formExposicion"));
        for (byte[] invalido : new byte[][]{new byte[0], {1, 2, 3}, new byte[5 * 1024 * 1024 + 1]}) {
            mvc.perform(exposicion(multipart("/empleado/exposiciones/nueva").file(archivo("png", invalido)),
                    empleado, "Prueba inválida")).andExpect(model().attributeHasErrors("formExposicion"));
        }
        assertThat(exposiciones.count()).isEqualTo(total);
        assertThat(eventos.findAll()).noneMatch(e -> e.accion.equals("CREAR_EXPOSICION"));
    }

    private void comprobarImagen(MockHttpServletRequestBuilder solicitud, String tipo, byte[] bytes) throws Exception {
        mvc.perform(solicitud).andExpect(status().isOk()).andExpect(content().contentType(tipo))
                .andExpect(content().bytes(bytes));
    }

    private MockMultipartFile archivo(String formato, byte[] bytes) {
        return new MockMultipartFile("imagenArchivo", "foto." + formato, "application/octet-stream", bytes);
    }

    private byte[] imagen(String formato) throws Exception {
        if ("webp".equals(formato)) {
            try (var recurso = getClass().getResourceAsStream("/static/img/cosmos.webp")) {
                return recurso.readAllBytes();
            }
        }
        var salida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(12, 8, BufferedImage.TYPE_INT_RGB), formato, salida);
        return salida.toByteArray();
    }

    private void cuenta(String correo, CodigoRol rol) {
        Usuario usuario = new Usuario();
        usuario.correo = correo;
        usuario.nombre = correo.split("@")[0];
        usuario.rol = roles.findById(rol).orElseThrow();
        usuario.passwordHash = cifrado.encode(PASSWORD);
        usuarios.save(usuario);
    }

    private MockHttpSession login(String correo, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf()).param("correo", correo).param("password", password))
                .andExpect(redirectedUrl("/panel")).andReturn().getRequest().getSession(false);
    }

    private void loginFallido(String correo, String password) throws Exception {
        mvc.perform(post("/login").with(csrf()).param("correo", correo).param("password", password))
                .andExpect(redirectedUrl("/login?error"));
    }

    private MockHttpServletRequestBuilder registro(String correo, String password, String confirmacion) {
        return post("/registro").with(csrf()).param("nombre", "Visitante de prueba").param("correo", correo)
                .param("password", password).param("confirmacion", confirmacion);
    }

    private void decidir(MockHttpSession admin, String correo, EstadoAprobacion decision) throws Exception {
        long id = usuarios.findByCorreo(correo).orElseThrow().id;
        mvc.perform(post("/admin/aprobaciones/{id}", id).session(admin).with(csrf()).param("decision", decision.name()))
                .andExpect(redirectedUrl("/admin/aprobaciones"));
    }

    private void bloquear(MockHttpSession admin, long id, boolean bloquear) throws Exception {
        mvc.perform(post("/admin/usuarios/{id}/estado", id).session(admin).with(csrf())
                .param("bloquear", String.valueOf(bloquear))).andExpect(redirectedUrl("/admin/usuarios"));
    }

    private long exposicionInicial() {
        return exposiciones.findAll().stream().filter(e -> e.disponible).findFirst().orElseThrow().id;
    }

    private MockHttpServletRequestBuilder exposicion(MockHttpServletRequestBuilder solicitud, MockHttpSession sesion,
                                                     String nombre) {
        return solicitud.session(sesion).with(csrf()).param("nombre", nombre).param("descripcion", "Una muestra")
                .param("categoria", "Universo").param("fecha", "2027-02-01").param("precio", "8.50");
    }
}
