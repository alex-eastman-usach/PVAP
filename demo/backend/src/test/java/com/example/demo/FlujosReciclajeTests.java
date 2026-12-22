package com.example.demo;

import com.example.demo.entity.*;
import com.example.demo.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class FlujosReciclajeTests {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:16-alpine"))
            .withDatabaseName("reciclaje")
            .withCopyFileToContainer(
                    MountableFile.forHostPath(Path.of("../db/01-schema.sql")),
                    "/docker-entrypoint-initdb.d/01-schema.sql");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UsuarioRepository usuarios;
    @Autowired CategoriaMaterialRepository categorias;
    @Autowired ServicioReciclajeRepository servicios;
    @Autowired ContratoServicioRepository contratos;
    @Autowired FormularioRecoleccionRepository formularios;
    @Autowired DocumentoTributarioSimuladoRepository documentos;
    @Autowired DeudaUsuarioRepository deudas;
    @Autowired MovimientoDeudaRepository movimientos;
    @Autowired PasswordEncoder encoder;

    private static final String PASSWORD = "PruebaLocal123";
    private Long servicioId;

    @BeforeEach
    void datos() {
        documentos.deleteAll();
        movimientos.deleteAll();
        deudas.deleteAll();
        contratos.deleteAll();
        formularios.deleteAll();
        servicios.deleteAll();
        categorias.deleteAll();
        usuarios.deleteAll();
        usuario("cliente@pvap.test", "Cliente prueba", "11-1", RolUsuario.CLIENTE, true);
        usuario("otro@pvap.test", "Otro cliente", "22-2", RolUsuario.CLIENTE, true);
        usuario("admin@pvap.test", "Admin prueba", "33-3", RolUsuario.ADMINISTRADOR, true);
        usuario("inactivo@pvap.test", "Inactivo", "44-4", RolUsuario.CLIENTE, false);
        CategoriaMaterial categoria = new CategoriaMaterial();
        categoria.setNombre("Papel");
        categorias.save(categoria);
        ServicioReciclaje servicio = servicio(categoria, "Papel activo", EstadoServicio.ACTIVO);
        servicioId = servicios.save(servicio).getId();
        servicios.save(servicio(categoria, "Papel inactivo", EstadoServicio.INACTIVO));
    }

    @Test
    void clienteContrataDocumentoReintentoAdminRetiraYClienteConsulta() throws Exception {
        mvc.perform(get("/api/servicios")).andExpect(status().isUnauthorized());
        MockHttpSession cliente = login("cliente@pvap.test");
        MockHttpSession otro = login("otro@pvap.test");
        MockHttpSession admin = login("admin@pvap.test");

        mvc.perform(get("/api/servicios").session(cliente))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post("/api/contratos").session(cliente)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(solicitud())))
                .andExpect(status().isForbidden());

        Map<String, Object> entrada = solicitud();
        entrada.put("comuna", "Fuera de cobertura");
        mvc.perform(post("/api/contratos").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(entrada)))
                .andExpect(status().isBadRequest());
        entrada = solicitud();
        entrada.put("montoTotal", 1);
        mvc.perform(post("/api/contratos").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(entrada)))
                .andExpect(status().isBadRequest());
        assertThat(contratos.count()).isZero();

        MvcResult creado = mvc.perform(post("/api/contratos").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(solicitud())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_RECOLECCION"))
                .andExpect(jsonPath("$.montoTotal").value(1785))
                .andReturn();
        long id = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
        String ruta = "/api/contratos/" + id;
        assertThat(contratos.findById(id).orElseThrow().getFechaAceptacionPolitica()).isNotNull();
        assertThat(contratos.count()).isEqualTo(1);

        mvc.perform(get(ruta).session(otro)).andExpect(status().isForbidden());
        mvc.perform(get(ruta + "/documento").session(otro)).andExpect(status().isForbidden());
        mvc.perform(get("/api/contratos/mis-contratos").session(otro))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/contratos").session(cliente)).andExpect(status().isForbidden());
        mvc.perform(get(ruta + "/documento").session(cliente))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.intentos").value(1));
        mvc.perform(get(ruta + "/documento/pdf").session(cliente)).andExpect(status().isConflict());
        mvc.perform(post(ruta + "/documento/reintento").session(cliente).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ACEPTADO"))
                .andExpect(jsonPath("$.intentos").value(2));
        mvc.perform(post(ruta + "/documento/reintento").session(cliente).with(csrf()))
                .andExpect(jsonPath("$.intentos").value(2));
        assertThat(documentos.count()).isEqualTo(1);
        byte[] bytes = mvc.perform(get(ruta + "/documento/pdf").session(cliente))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        try (var pdf = Loader.loadPDF(bytes)) {
            assertThat(new PDFTextStripper().getText(pdf)).contains("Sin valor tributario", "IVA 19%", "FACTURA SIMULADA");
        }

        Map<String, Object> programacion = Map.of("fechaProgramada", LocalDate.now().plusDays(2).toString(),
                "encargado", "Encargado prueba", "ruta", "Ruta Centro");
        mvc.perform(patch(ruta + "/programacion").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(programacion)))
                .andExpect(status().isForbidden());
        mvc.perform(post(ruta + "/cierre").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"pesoRealKg\":12}"))
                .andExpect(status().isConflict());
        mvc.perform(patch(ruta + "/programacion").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(programacion)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PROGRAMADO"));
        mvc.perform(get("/api/contratos").param("estado", "PROGRAMADO").session(admin))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(patch(ruta + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"EN_PROCESO\"}"))
                .andExpect(status().isOk());
        mvc.perform(post(ruta + "/cierre").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"pesoRealKg\":-1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(ruta + "/cierre").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"pesoRealKg\":11.25}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("COMPLETADO"))
                .andExpect(jsonPath("$.pesoRealKg").value(11.25)).andExpect(jsonPath("$.fechaEfectiva").isNotEmpty());
        mvc.perform(get("/api/contratos/mis-contratos").session(cliente))
                .andExpect(jsonPath("$[0].estado").value("COMPLETADO"))
                .andExpect(jsonPath("$[0].pesoRealKg").value(11.25));
        mvc.perform(patch(ruta + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CANCELADO\",\"motivo\":\"tarde\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/logout").session(cliente).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void cancelacionNoGeneraKilosYBoleta() throws Exception {
        MockHttpSession cliente = login("cliente@pvap.test");
        MockHttpSession admin = login("admin@pvap.test");
        Map<String, Object> entrada = solicitud();
        entrada.put("tipoDocumento", "BOLETA_SIMULADA");
        entrada.remove("rutReceptor");
        entrada.remove("razonSocialReceptor");
        entrada.remove("giro");
        String respuesta = mvc.perform(post("/api/contratos").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(entrada)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(respuesta).get("id").asLong();
        String ruta = "/api/contratos/" + id;
        mvc.perform(get(ruta + "/documento").session(cliente))
                .andExpect(jsonPath("$.tipoDocumento").value("BOLETA_SIMULADA"));
        mvc.perform(patch(ruta + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CANCELADO\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch(ruta + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CANCELADO\",\"motivo\":\"Solicitud ficticia\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADO"));
        ContratoServicio persistido = contratos.findById(id).orElseThrow();
        assertThat(persistido.getPesoRealKg()).isNull();
        assertThat(persistido.getMotivoCancelacion()).isEqualTo("Solicitud ficticia");
        assertThat(persistido.getFechaEfectiva()).isNull();
    }

    @Test
    void cuentasInactivasBloqueoYProteccionCsrf() throws Exception {
        mvc.perform(post("/api/auth/login").param("email", "cliente@pvap.test").param("password", PASSWORD))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", "inactivo@pvap.test").param("password", PASSWORD))
                .andExpect(status().isUnauthorized());
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).param("email", "otro@pvap.test").param("password", "incorrecta"))
                    .andExpect(status().isUnauthorized());
        }
        assertThat(usuarios.findByEmail("otro@pvap.test").orElseThrow().getBloqueadoHasta()).isNotNull();
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", "otro@pvap.test").param("password", PASSWORD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deudasAbonosPagoTotalYCancelacionConSaldoAFavor() throws Exception {
        mvc.perform(get("/api/deudas")).andExpect(status().isUnauthorized());
        MockHttpSession cliente = login("cliente@pvap.test");
        MockHttpSession otro = login("otro@pvap.test");
        MockHttpSession admin = login("admin@pvap.test");

        mvc.perform(get("/api/deudas").session(admin)).andExpect(status().isForbidden());
        mvc.perform(post("/api/deudas/pagar-todo").session(admin).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/deudas").session(cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoPendiente").value(0))
                .andExpect(jsonPath("$.movimientos.length()").value(0));
        mvc.perform(post("/api/deudas/pagar-todo").session(cliente).with(csrf()))
                .andExpect(status().isConflict());

        MvcResult c1 = mvc.perform(post("/api/contratos").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(solicitud())))
                .andExpect(status().isCreated()).andReturn();
        long id1 = json.readTree(c1.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/deudas").session(cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoPendiente").value(1785))
                .andExpect(jsonPath("$.movimientos.length()").value(1))
                .andExpect(jsonPath("$.movimientos[0].tipo").value("CARGO_CONTRATO"));
        mvc.perform(get("/api/deudas").session(otro))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoPendiente").value(0))
                .andExpect(jsonPath("$.movimientos.length()").value(0));

        mvc.perform(post("/api/deudas/abonar").session(cliente)
                .contentType(MediaType.APPLICATION_JSON).content("{\"monto\":500}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/deudas/abonar").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"monto\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/deudas/abonar").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"monto\":-100}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/deudas/abonar").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"monto\":100.5}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/deudas/abonar").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"monto\":1785}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/deudas/abonar").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"monto\":2000}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/deudas/abonar").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"monto\":500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoPendiente").value(1285))
                .andExpect(jsonPath("$.movimientos[0].tipo").value("ABONO"));

        mvc.perform(patch("/api/contratos/" + id1 + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"CANCELADO\",\"motivo\":\"Cancelación con abono\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADO"));

        Long clienteId = usuarios.findByEmail("cliente@pvap.test").orElseThrow().getId();
        assertThat(deudas.findByUsuarioId(clienteId).orElseThrow().getSaldoPendiente())
                .isEqualByComparingTo("-500");
        mvc.perform(get("/api/deudas").session(cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoPendiente").value(-500))
                .andExpect(jsonPath("$.movimientos[0].tipo").value("AJUSTE_CANCELACION"));

        mvc.perform(post("/api/deudas/abonar").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"monto\":100}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/deudas/pagar-todo").session(cliente).with(csrf()))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/contratos").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(solicitud())))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/deudas").session(cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoPendiente").value(1285));

        mvc.perform(post("/api/deudas/pagar-todo").session(cliente).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoPendiente").value(0))
                .andExpect(jsonPath("$.movimientos[0].tipo").value("PAGO_TOTAL"))
                .andExpect(jsonPath("$.movimientos[0].monto").value(1285));

        assertThat(movimientos.findByUsuarioIdOrderByIdDesc(clienteId)).hasSize(5);
    }

    private MockHttpSession login(String email) throws Exception {
        MvcResult token = mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        JsonNode csrf = json.readTree(token.getResponse().getContentAsString());
        MockHttpSession session = (MockHttpSession) token.getRequest().getSession(false);
        MvcResult result = mvc.perform(post("/api/auth/login").session(session)
                .header(csrf.get("headerName").asText(), csrf.get("token").asText())
                .param("email", email).param("password", PASSWORD))
                .andExpect(status().isNoContent()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private Map<String, Object> solicitud() {
        Map<String, Object> datos = new HashMap<>();
        datos.put("servicioId", servicioId);
        datos.put("material", "Papel");
        datos.put("pesoEstimadoKg", 12.5);
        datos.put("direccionRetiro", "Calle ficticia 123");
        datos.put("comuna", "Santiago");
        datos.put("fechaPreferida", LocalDate.now().plusDays(1).toString());
        datos.put("franjaHoraria", "Mañana");
        datos.put("frecuencia", "UNICA");
        datos.put("tipoDocumento", "FACTURA_SIMULADA");
        datos.put("rutReceptor", "00.000.000-0");
        datos.put("razonSocialReceptor", "Empresa ficticia");
        datos.put("giro", "Papelería");
        datos.put("aceptaPolitica", true);
        return datos;
    }

    private void usuario(String email, String nombre, String rut, RolUsuario rol, boolean activo) {
        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setNombre(nombre);
        usuario.setRut(rut);
        usuario.setRol(rol);
        usuario.setActivo(activo);
        usuario.setPassword(encoder.encode(PASSWORD));
        usuarios.save(usuario);
    }

    private ServicioReciclaje servicio(CategoriaMaterial categoria, String nombre, EstadoServicio estado) {
        ServicioReciclaje servicio = new ServicioReciclaje();
        servicio.setCategoria(categoria);
        servicio.setNombre(nombre);
        servicio.setEstado(estado);
        servicio.setPrecioBase(new BigDecimal("120"));
        servicio.setUnidadMedida("kg");
        servicio.setCobertura("Santiago|Maipú");
        servicio.setFrecuenciasDisponibles("UNICA|SEMANAL");
        return servicio;
    }
}
