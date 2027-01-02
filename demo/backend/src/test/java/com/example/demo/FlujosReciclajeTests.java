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
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.concurrent.*;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FlujosReciclajeTests {
    static class RelojPrueba extends Clock {
        private final ZoneId zona = ZoneId.of("America/Santiago");
        private Instant tiempo;
        void fijar(LocalDate dia, int hora, int minuto) {
            tiempo = dia.atTime(hora, minuto).atZone(zona).toInstant();
        }
        public ZoneId getZone() { return zona; }
        public Clock withZone(ZoneId otra) { return Clock.fixed(tiempo, otra); }
        public Instant instant() { return tiempo; }
    }

    @TestConfiguration
    static class Config {
        @Bean @Primary RelojPrueba relojDePrueba() { return new RelojPrueba(); }
    }

    private static final LocalDate HOY = LocalDate.of(2026, 12, 10);
    @Autowired RelojPrueba reloj;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UsuarioRepository usuarios;
    @Autowired CategoriaMaterialRepository categorias;
    @Autowired ServicioReciclajeRepository servicios;
    @Autowired ContratoServicioRepository contratos;
    @Autowired DocumentoTributarioSimuladoRepository documentos;
    @Autowired PasswordEncoder encoder;

    private static final String PASSWORD = "PruebaLocal123";
    private Long servicioId;

    @BeforeEach
    void datos() {
        reloj.fijar(HOY, 9, 0);
        documentos.deleteAll();
        contratos.deleteAll();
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
        // Visitante sin sesión puede ver el catálogo público de servicios activos, pero no los contratos.
        mvc.perform(get("/api/servicios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/contratos/mis-contratos")).andExpect(status().isUnauthorized());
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
        entrada.put("fechaPreferida", HOY.toString());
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
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(
                        String.format("PVAP-D-%08d.pdf", id))))
                .andReturn().getResponse().getContentAsByteArray();
        try (var pdf = Loader.loadPDF(bytes)) {
            assertThat(new PDFTextStripper().getText(pdf)).contains("Sin valor tributario", "IVA 19%", "FACTURA SIMULADA", "$1.785", "Empresa ficticia",
                    "RETIRO SOLICITADO", "Calle ficticia 123, Santiago", "11/12/2026");
        }

        Map<String, Object> programacion = Map.of("fechaProgramada", HOY.plusDays(2).toString(),
                "encargado", "Encargado prueba", "ruta", "Ruta Centro");
        mvc.perform(patch(ruta + "/programacion").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(programacion)))
                .andExpect(status().isForbidden());
        mvc.perform(post(ruta + "/cierre").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"pesoRealKg\":12}"))
                .andExpect(status().isConflict());
        Map<String, Object> programacionHoy = Map.of("fechaProgramada", HOY.toString(),
                "encargado", "Encargado prueba", "ruta", "Ruta Centro");
        mvc.perform(patch(ruta + "/programacion").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(programacionHoy)))
                .andExpect(status().isBadRequest());
        mvc.perform(patch(ruta + "/programacion").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(programacion)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PROGRAMADO"));
        mvc.perform(get("/api/contratos").param("estado", "PROGRAMADO").session(admin))
                .andExpect(jsonPath("$.length()").value(1));
        iniciar(admin, ruta).andExpect(status().isConflict());
        reloj.fijar(HOY.plusDays(2), 8, 59);
        iniciar(admin, ruta).andExpect(status().isConflict());
        reloj.fijar(HOY.plusDays(2), 13, 0);
        iniciar(admin, ruta).andExpect(status().isConflict());
        reloj.fijar(HOY.plusDays(2), 9, 0);
        mvc.perform(patch(ruta + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"EN_PROCESO\"}"))
                .andExpect(status().isOk());
        mvc.perform(post(ruta + "/cierre").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"pesoRealKg\":-1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(ruta + "/cierre").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"pesoRealKg\":0}"))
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
        mvc.perform(get(ruta + "/documento").session(cliente))
                .andExpect(jsonPath("$.estado").value("ANULADO"));
        mvc.perform(post(ruta + "/documento/reintento").session(admin).with(csrf()))
                .andExpect(status().isConflict());
        mvc.perform(get(ruta + "/documento/pdf").session(cliente)).andExpect(status().isConflict());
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
    void facturaConDigitoVerificadorIncorrectoSeRechaza() throws Exception {
        MockHttpSession cliente = login("cliente@pvap.test");
        Map<String, Object> entrada = solicitud();
        entrada.put("rutReceptor", "11.111.111-5");
        mvc.perform(post("/api/contratos").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(entrada)))
                .andExpect(status().isBadRequest());
        assertThat(contratos.count()).isZero();
        assertThat(documentos.count()).isZero();
    }
    
    private ResultActions iniciar(MockHttpSession admin, String ruta) throws Exception {
        return mvc.perform(patch(ruta + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"EN_PROCESO\"}"));
    }

    private ResultActions contratar(MockHttpSession sesion, Map<String, Object> datos) throws Exception {
        return mvc.perform(post("/api/contratos").session(sesion).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(datos)));
    }

    private ResultActions programar(MockHttpSession admin, long id, int dias) throws Exception {
        var datos = Map.of("fechaProgramada", HOY.plusDays(dias).toString(), "encargado", "Ana");
        return mvc.perform(patch("/api/contratos/" + id + "/programacion").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(datos)));
    }

    @Test
    void respetaAnticipacionExactaYRechazaFranjasInventadas() throws Exception {
        var cliente = login("cliente@pvap.test");
        var datos = solicitud();
        datos.put("franjaHoraria", "Noche");
        contratar(cliente, datos).andExpect(status().isBadRequest());
        contratar(cliente, solicitud()).andExpect(status().isCreated());
        reloj.fijar(HOY, 9, 1);
        contratar(cliente, solicitud()).andExpect(status().isBadRequest());
        datos.put("franjaHoraria", "Tarde (14:00–18:00)");
        contratar(cliente, datos).andExpect(status().isCreated());
        mvc.perform(get("/api/contratos/disponibilidad").session(cliente))
                .andExpect(jsonPath("$.turnos.length()").value(14))
                .andExpect(jsonPath("$.turnos[2].enPlazo").value(false))
                .andExpect(jsonPath("$.turnos[2].disponibles").value(0))
                .andExpect(jsonPath("$.turnos[3].disponibles").value(1));
    }

    @Test
    void unaReservaNoSeDuplicaAlConfirmarYSeLiberaAlMoverOCancelar() throws Exception {
        var cliente = login("cliente@pvap.test");
        var admin = login("admin@pvap.test");
        var otro = login("otro@pvap.test");
        contratar(cliente, solicitud()).andExpect(status().isCreated());
        long id = contratos.findAll().getFirst().getId();
        var datos = solicitud();
        datos.put("franjaHoraria", "09:00 - 13:00");
        contratar(otro, datos).andExpect(status().isCreated());
        contratar(cliente, solicitud()).andExpect(status().isConflict());
        programar(admin, id, 1).andExpect(status().isOk());
        programar(admin, id, 2).andExpect(status().isOk());
        contratar(cliente, solicitud()).andExpect(status().isCreated());
        programar(admin, id, 1).andExpect(status().isConflict());
        assertThat(contratos.findById(id).orElseThrow().getFechaProgramada()).isEqualTo(HOY.plusDays(2));
        mvc.perform(patch("/api/contratos/" + id + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CANCELADO\",\"motivo\":\"Cambio\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/contratos/disponibilidad").session(cliente))
                .andExpect(jsonPath("$.turnos[2].disponibles").value(0))
                .andExpect(jsonPath("$.turnos[4].disponibles").value(2));
        assertThat(documentos.count()).isEqualTo(3);
    }

    @Test
    void soloUnaDeDosSolicitudesSimultaneasObtieneElUltimoCupo() throws Exception {
        var cliente = login("cliente@pvap.test");
        var otro = login("otro@pvap.test");
        contratar(cliente, solicitud()).andExpect(status().isCreated());
        var inicio = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> respuestas = new ArrayList<>();
            for (var sesion : List.of(cliente, otro)) {
                respuestas.add(pool.submit(() -> {
                    inicio.await(5, TimeUnit.SECONDS);
                    return contratar(sesion, solicitud()).andReturn().getResponse().getStatus();
                }));
            }
            assertThat(List.of(respuestas.get(0).get(10, TimeUnit.SECONDS),
                    respuestas.get(1).get(10, TimeUnit.SECONDS))).containsExactlyInAnyOrder(201, 409);
        }
        assertThat(contratos.count()).isEqualTo(2);
        assertThat(documentos.count()).isEqualTo(2);
    }

    @Test
    void facturacionRespetaPropiedadYConservaFolioAlReintentar() throws Exception {
        var cliente = login("cliente@pvap.test");
        var otro = login("otro@pvap.test");
        var admin = login("admin@pvap.test");
        contratar(cliente, solicitud()).andExpect(status().isCreated());
        String url = "/api/contratos/documentos";
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(get(url).session(otro)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(url).session(cliente)).andExpect(jsonPath("$[0].receptor").value("Empresa ficticia"));
        var doc = documentos.findAll().getFirst();
        String ruta = "/api/contratos/" + doc.getContrato().getId() + "/documento";
        mvc.perform(post(ruta + "/reintento").session(otro).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(ruta + "/reintento").session(admin).with(csrf()))
                .andExpect(jsonPath("$.folio").value(doc.getFolioSimulado()))
                .andExpect(jsonPath("$.estado").value("ACEPTADO"));
        mvc.perform(get(ruta + "/pdf").session(otro)).andExpect(status().isForbidden());
        contratar(otro, solicitud()).andExpect(status().isCreated());
        mvc.perform(get(url).session(admin)).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get(url).session(cliente)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void agendaSoloAdminMuestraLaSemanaElegidaYSigueLaReprogramacion() throws Exception {
        var admin = login("admin@pvap.test");
        var cliente = login("cliente@pvap.test");
        String ruta = "/api/contratos/agenda";
        contratar(cliente, solicitud()).andExpect(status().isCreated());
        mvc.perform(get(ruta).session(cliente)).andExpect(status().isForbidden());
        mvc.perform(get(ruta).session(admin)).andExpect(jsonPath("$.visitas.length()").value(1))
                .andExpect(jsonPath("$.visitas[0].comuna").value("Santiago"))
                .andExpect(jsonPath("$.visitas[0].rutReceptor").doesNotExist())
                .andExpect(jsonPath("$.disponibilidad.turnos[2].ocupados").value(1));
        long id = contratos.findAll().getFirst().getId();
        programar(admin, id, 7).andExpect(status().isOk());
        mvc.perform(get(ruta).session(admin)).andExpect(jsonPath("$.visitas.length()").value(0));
        mvc.perform(get(ruta).session(admin).param("desde", HOY.plusDays(7).toString()))
                .andExpect(jsonPath("$.visitas[0].encargado").value("Ana"))
                .andExpect(jsonPath("$.disponibilidad.turnos[0].ocupados").value(1));
        mvc.perform(patch("/api/contratos/" + id + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CANCELADO\",\"motivo\":\"Cambio\"}"))
                .andExpect(status().isOk());
        mvc.perform(get(ruta).session(admin).param("desde", HOY.plusDays(7).toString()))
                .andExpect(jsonPath("$.visitas.length()").value(0));
    }

    @Test
    void pesoYConsentimientoSeValidanAntesDeReservar() throws Exception {
        var cliente = login("cliente@pvap.test");
        mvc.perform(get("/api/servicios/" + servicioId).session(cliente))
                .andExpect(jsonPath("$.maxKg").value(500));
        for (Number peso : List.of(0, -1, 500.01, 49999.99, 50000, 12.345)) {
            var datos = solicitud();
            datos.put("pesoEstimadoKg", peso);
            contratar(cliente, datos).andExpect(status().isBadRequest());
        }
        var datos = solicitud();
        datos.put("aceptaPolitica", false);
        contratar(cliente, datos).andExpect(status().isBadRequest());
        datos = solicitud();
        datos.put("direccionRetiro", "12345");
        contratar(cliente, datos).andExpect(status().isBadRequest());
        assertThat(contratos.count()).isZero();
        assertThat(documentos.count()).isZero();
    }

    @Test
    void kilosPorTurnoSeCompruebanAlCrearYMoverSinDuplicarAlConfirmar() throws Exception {
        var cliente = login("cliente@pvap.test");
        var admin = login("admin@pvap.test");
        var datos = solicitud();
        datos.put("pesoEstimadoKg", 500);
        contratar(cliente, datos).andExpect(status().isCreated());
        long id = contratos.findAll().getFirst().getId();
        programar(admin, id, 1).andExpect(status().isOk());
        mvc.perform(get("/api/contratos/disponibilidad").session(cliente))
                .andExpect(jsonPath("$.turnos[2].restantesKg").value(300))
                .andExpect(jsonPath("$.turnos[2].disponibles").value(1));
        datos.put("pesoEstimadoKg", 300.01);
        contratar(cliente, datos).andExpect(status().isConflict());
        datos.put("fechaPreferida", HOY.plusDays(2).toString());
        contratar(cliente, datos).andExpect(status().isCreated());
        programar(admin, id, 2).andExpect(status().isConflict());
        assertThat(contratos.findById(id).orElseThrow().getFechaProgramada()).isEqualTo(HOY.plusDays(1));
        datos.put("fechaPreferida", HOY.plusDays(1).toString());
        datos.put("pesoEstimadoKg", 300);
        contratar(cliente, datos).andExpect(status().isCreated());
        mvc.perform(get("/api/contratos/disponibilidad").session(cliente))
                .andExpect(jsonPath("$.turnos[2].restantesKg").value(0))
                .andExpect(jsonPath("$.turnos[2].reservadosKg").value(800))
                .andExpect(jsonPath("$.turnos[3].reservadosKg").value(0));
        mvc.perform(patch("/api/contratos/" + id + "/estado").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(
                        Map.of("estado", "CANCELADO", "motivo", "Prueba de capacidad"))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/contratos/disponibilidad").session(cliente))
                .andExpect(jsonPath("$.turnos[2].restantesKg").value(500));
        assertThat(documentos.count()).isEqualTo(3);
    }

    @Test
    void dosPeticionesGrandesSimultaneasCompitenPorElPesoAunqueHayaDosCupos() throws Exception {
        var datos = solicitud();
        datos.put("pesoEstimadoKg", 400.01);
        var sesiones = List.of(login("cliente@pvap.test"), login("otro@pvap.test"));
        var inicio = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> codigos = new ArrayList<>();
            for (var sesion : sesiones) {
                codigos.add(pool.submit(() -> {
                    inicio.await(5, TimeUnit.SECONDS);
                    return contratar(sesion, datos).andReturn().getResponse().getStatus();
                }));
            }
            assertThat(List.of(codigos.getFirst().get(10, TimeUnit.SECONDS), codigos.getLast().get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        }
        assertThat(contratos.count()).isOne();
        assertThat(documentos.count()).isOne();
    }

    @Test
    void elHistorialSeConservaSinDuplicarLaAceptacion() throws Exception {
        var cliente = login("cliente@pvap.test");
        contratar(cliente, solicitud()).andExpect(status().isCreated());
        var url = "/api/contratos/" + contratos.findAll().getFirst().getId() + "/documento";
        reloj.fijar(HOY, 9, 20);
        for (int i = 0; i < 2; i++) {
            mvc.perform(post(url + "/reintento").session(cliente).with(csrf()))
                    .andExpect(jsonPath("$.intentos").value(2));
        }
        mvc.perform(get(url).session(cliente))
                .andExpect(jsonPath("$.historial.length()").value(2))
                .andExpect(jsonPath("$.historial[0].estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.historial[1].estado").value("ACEPTADO"))
                .andExpect(jsonPath("$.historial[1].fecha").value("2026-12-10T09:20:00"));
    }

    @Test
    void rangoDeContratoYSolicitudDeCancelacionConValidacionAdmin() throws Exception {
        MockHttpSession cliente = login("cliente@pvap.test");
        MockHttpSession otro = login("otro@pvap.test");
        MockHttpSession admin = login("admin@pvap.test");

        Map<String, Object> entrada = solicitud();
        entrada.put("frecuencia", "SEMANAL");
        MvcResult creado = mvc.perform(post("/api/contratos").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(entrada)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fechaPreferida").value(HOY.plusDays(1).toString()))
                .andExpect(jsonPath("$.fechaTermino").value(HOY.plusDays(7).toString()))
                .andExpect(jsonPath("$.solicitudCancelacion").value(false))
                .andReturn();
        long id = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
        String ruta = "/api/contratos/" + id;

        // Otro cliente no puede solicitar cancelación sobre un contrato ajeno.
        mvc.perform(post(ruta + "/solicitar-cancelacion").session(otro).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"No es mio\"}"))
                .andExpect(status().isForbidden());

        // Cliente envía solicitud de cancelación.
        mvc.perform(post(ruta + "/solicitar-cancelacion").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Cambio de horario de bodega\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitudCancelacion").value(true))
                .andExpect(jsonPath("$.motivoSolicitudCancelacion").value("Cambio de horario de bodega"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE_RECOLECCION"));

        // No permite duplicar una solicitud pendiente.
        mvc.perform(post(ruta + "/solicitar-cancelacion").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Segundo intento\"}"))
                .andExpect(status().isConflict());

        // Admin no puede rechazar sin indicar motivo.
        mvc.perform(post(ruta + "/resolver-cancelacion").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"aprobar\":false,\"respuesta\":\"\"}"))
                .andExpect(status().isBadRequest());

        // Admin rechaza la solicitud -> el contrato sigue activo con la respuesta registrada.
        mvc.perform(post(ruta + "/resolver-cancelacion").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"aprobar\":false,\"respuesta\":\"Ruta ya asignada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitudCancelacion").value(false))
                .andExpect(jsonPath("$.respuestaCancelacion").value("Ruta ya asignada"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE_RECOLECCION"));

        // Cliente vuelve a solicitar y esta vez el admin aprueba -> contrato pasa a CANCELADO y documento a ANULADO.
        mvc.perform(post(ruta + "/solicitar-cancelacion").session(cliente).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Cierre temporal\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitudCancelacion").value(true));

        mvc.perform(post(ruta + "/resolver-cancelacion").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"aprobar\":true,\"respuesta\":\"Aprobada por administración\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitudCancelacion").value(false))
                .andExpect(jsonPath("$.estado").value("CANCELADO"))
                .andExpect(jsonPath("$.respuestaCancelacion").value("Aprobada por administración"));

        mvc.perform(get(ruta + "/documento").session(cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADO"));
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
        datos.put("fechaPreferida", HOY.plusDays(1).toString());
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
