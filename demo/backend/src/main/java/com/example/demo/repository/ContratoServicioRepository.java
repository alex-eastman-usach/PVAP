package com.example.demo.repository;

import com.example.demo.entity.*;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ContratoServicioRepository {
    private static final String BASE_SELECT = """
            SELECT cs.id, cs.codigo_seguimiento, cs.fecha_contratacion, cs.monto_total,
                   cs.estado, cs.cliente_id, cs.servicio_id, cs.formulario_id,
                   cs.fecha_programada, cs.encargado, cs.ruta, cs.peso_real_kg,
                   cs.fecha_efectiva, cs.motivo_cancelacion, cs.fecha_aceptacion_politica,
                   cs.nombre_servicio_contratado, cs.material_contratado,
                   cs.tarifa_aplicada, cs.unidad_aplicada,
                   cli.id AS cli_id, cli.nombre AS cli_nombre, cli.rut AS cli_rut,
                   cli.email AS cli_email, cli.password AS cli_password, cli.rol AS cli_rol,
                   cli.activo AS cli_activo, cli.intentos_fallidos AS cli_intentos_fallidos,
                   cli.bloqueado_hasta AS cli_bloqueado_hasta,
                   srv.id AS srv_id, srv.nombre AS srv_nombre, srv.descripcion AS srv_descripcion,
                   srv.precio_base AS srv_precio_base, srv.unidad_medida AS srv_unidad_medida,
                   srv.estado AS srv_estado, srv.categoria_id AS srv_categoria_id,
                   srv.cobertura AS srv_cobertura,
                   srv.frecuencias_disponibles AS srv_frecuencias_disponibles,
                   cat.id AS cat_id, cat.nombre AS cat_nombre, cat.descripcion AS cat_descripcion,
                   frm.id AS frm_id, frm.direccion_retiro AS frm_direccion_retiro,
                   frm.comuna AS frm_comuna, frm.fecha_preferida AS frm_fecha_preferida,
                   frm.franja_horaria AS frm_franja_horaria,
                   frm.peso_estimado_kg AS frm_peso_estimado_kg,
                   frm.observaciones AS frm_observaciones, frm.frecuencia AS frm_frecuencia
            FROM contrato_servicio cs
            LEFT JOIN usuario cli ON cs.cliente_id = cli.id
            LEFT JOIN servicio_reciclaje srv ON cs.servicio_id = srv.id
            LEFT JOIN categoria_material cat ON srv.categoria_id = cat.id
            LEFT JOIN formulario_recoleccion frm ON cs.formulario_id = frm.id
            """;

    private final JdbcClient jdbc;

    public ContratoServicioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<ContratoServicio> findByCodigoSeguimiento(String codigoSeguimiento) {
        return jdbc.sql(BASE_SELECT + " WHERE cs.codigo_seguimiento = :codigoSeguimiento")
                .param("codigoSeguimiento", codigoSeguimiento, Types.VARCHAR)
                .query(ContratoServicioRepository::mapRow)
                .optional();
    }

    public List<ContratoServicio> findByClienteIdOrderByIdDesc(Long clienteId) {
        return jdbc.sql(BASE_SELECT + " WHERE cs.cliente_id = :clienteId ORDER BY cs.id DESC")
                .param("clienteId", clienteId, Types.BIGINT)
                .query(ContratoServicioRepository::mapRow)
                .list();
    }

    public List<ContratoServicio> findByClienteId(Long clienteId) {
        return jdbc.sql(BASE_SELECT + " WHERE cs.cliente_id = :clienteId ORDER BY cs.id")
                .param("clienteId", clienteId, Types.BIGINT)
                .query(ContratoServicioRepository::mapRow)
                .list();
    }

    public List<ContratoServicio> findAllByOrderByIdDesc() {
        return jdbc.sql(BASE_SELECT + " ORDER BY cs.id DESC")
                .query(ContratoServicioRepository::mapRow)
                .list();
    }

    public List<ContratoServicio> findByEstadoOrderByIdDesc(EstadoContrato estado) {
        return jdbc.sql(BASE_SELECT + " WHERE cs.estado = :estado ORDER BY cs.id DESC")
                .param("estado", estado != null ? estado.name() : null, Types.VARCHAR)
                .query(ContratoServicioRepository::mapRow)
                .list();
    }

    public Optional<ContratoServicio> bloquear(Long id) {
        return jdbc.sql(BASE_SELECT + " WHERE cs.id = :id FOR UPDATE OF cs")
                .param("id", id, Types.BIGINT)
                .query(ContratoServicioRepository::mapRow)
                .optional();
    }

    public Optional<ContratoServicio> findById(Long id) {
        return jdbc.sql(BASE_SELECT + " WHERE cs.id = :id")
                .param("id", id, Types.BIGINT)
                .query(ContratoServicioRepository::mapRow)
                .optional();
    }

    public List<ContratoServicio> findAll() {
        return jdbc.sql(BASE_SELECT + " ORDER BY cs.id")
                .query(ContratoServicioRepository::mapRow)
                .list();
    }

    public ContratoServicio save(ContratoServicio contrato) {
        if (contrato.getId() == null) {
            Long id = bindParams(jdbc.sql("""
                    INSERT INTO contrato_servicio (
                        codigo_seguimiento, fecha_contratacion, monto_total, estado,
                        cliente_id, servicio_id, formulario_id, fecha_programada,
                        encargado, ruta, peso_real_kg, fecha_efectiva,
                        motivo_cancelacion, fecha_aceptacion_politica,
                        nombre_servicio_contratado, material_contratado,
                        tarifa_aplicada, unidad_aplicada
                    ) VALUES (
                        :codigoSeguimiento, :fechaContratacion, :montoTotal, :estado,
                        :clienteId, :servicioId, :formularioId, :fechaProgramada,
                        :encargado, :ruta, :pesoRealKg, :fechaEfectiva,
                        :motivoCancelacion, :fechaAceptacionPolitica,
                        :nombreServicioContratado, :materialContratado,
                        :tarifaAplicada, :unidadAplicada
                    )
                    RETURNING id
                    """), contrato)
                    .query(Long.class)
                    .single();
            contrato.setId(id);
            return contrato;
        }
        int filas = bindParams(jdbc.sql("""
                UPDATE contrato_servicio
                SET codigo_seguimiento = :codigoSeguimiento,
                    fecha_contratacion = :fechaContratacion,
                    monto_total = :montoTotal,
                    estado = :estado,
                    cliente_id = :clienteId,
                    servicio_id = :servicioId,
                    formulario_id = :formularioId,
                    fecha_programada = :fechaProgramada,
                    encargado = :encargado,
                    ruta = :ruta,
                    peso_real_kg = :pesoRealKg,
                    fecha_efectiva = :fechaEfectiva,
                    motivo_cancelacion = :motivoCancelacion,
                    fecha_aceptacion_politica = :fechaAceptacionPolitica,
                    nombre_servicio_contratado = :nombreServicioContratado,
                    material_contratado = :materialContratado,
                    tarifa_aplicada = :tarifaAplicada,
                    unidad_aplicada = :unidadAplicada
                WHERE id = :id
                """), contrato)
                .param("id", contrato.getId(), Types.BIGINT)
                .update();
        if (filas == 0) {
            throw new IllegalStateException("No existe ContratoServicio con id=" + contrato.getId());
        }
        return contrato;
    }

    public void deleteById(Long id) {
        jdbc.sql("DELETE FROM contrato_servicio WHERE id = :id")
                .param("id", id, Types.BIGINT)
                .update();
    }

    public void deleteAll() {
        jdbc.sql("DELETE FROM contrato_servicio").update();
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM contrato_servicio")
                .query(Long.class)
                .single();
    }

    private static JdbcClient.StatementSpec bindParams(JdbcClient.StatementSpec spec, ContratoServicio c) {
        return spec
                .param("codigoSeguimiento", c.getCodigoSeguimiento(), Types.VARCHAR)
                .param("fechaContratacion", toTimestamp(c.getFechaContratacion()), Types.TIMESTAMP)
                .param("montoTotal", c.getMontoTotal(), Types.NUMERIC)
                .param("estado", c.getEstado() != null ? c.getEstado().name() : null, Types.VARCHAR)
                .param("clienteId", c.getCliente() != null ? c.getCliente().getId() : null, Types.BIGINT)
                .param("servicioId", c.getServicio() != null ? c.getServicio().getId() : null, Types.BIGINT)
                .param("formularioId", c.getFormulario() != null ? c.getFormulario().getId() : null, Types.BIGINT)
                .param("fechaProgramada", toDate(c.getFechaProgramada()), Types.DATE)
                .param("encargado", c.getEncargado(), Types.VARCHAR)
                .param("ruta", c.getRuta(), Types.VARCHAR)
                .param("pesoRealKg", c.getPesoRealKg(), Types.NUMERIC)
                .param("fechaEfectiva", toTimestamp(c.getFechaEfectiva()), Types.TIMESTAMP)
                .param("motivoCancelacion", c.getMotivoCancelacion(), Types.VARCHAR)
                .param("fechaAceptacionPolitica", toTimestamp(c.getFechaAceptacionPolitica()), Types.TIMESTAMP)
                .param("nombreServicioContratado", c.getNombreServicioContratado(), Types.VARCHAR)
                .param("materialContratado", c.getMaterialContratado(), Types.VARCHAR)
                .param("tarifaAplicada", c.getTarifaAplicada(), Types.NUMERIC)
                .param("unidadAplicada", c.getUnidadAplicada(), Types.VARCHAR);
    }

    private static ContratoServicio mapRow(ResultSet rs, int rowNum) throws SQLException {
        ContratoServicio c = new ContratoServicio();
        c.setId(rs.getObject("id", Long.class));
        c.setCodigoSeguimiento(rs.getString("codigo_seguimiento"));
        c.setFechaContratacion(toLocalDateTime(rs, "fecha_contratacion"));
        c.setMontoTotal(rs.getBigDecimal("monto_total"));
        String estado = rs.getString("estado");
        c.setEstado(estado != null ? EstadoContrato.valueOf(estado) : null);
        c.setFechaProgramada(toLocalDate(rs, "fecha_programada"));
        c.setEncargado(rs.getString("encargado"));
        c.setRuta(rs.getString("ruta"));
        c.setPesoRealKg(rs.getBigDecimal("peso_real_kg"));
        c.setFechaEfectiva(toLocalDateTime(rs, "fecha_efectiva"));
        c.setMotivoCancelacion(rs.getString("motivo_cancelacion"));
        c.setFechaAceptacionPolitica(toLocalDateTime(rs, "fecha_aceptacion_politica"));
        c.setNombreServicioContratado(rs.getString("nombre_servicio_contratado"));
        c.setMaterialContratado(rs.getString("material_contratado"));
        c.setTarifaAplicada(rs.getBigDecimal("tarifa_aplicada"));
        c.setUnidadAplicada(rs.getString("unidad_aplicada"));

        Long cliId = rs.getObject("cli_id", Long.class);
        if (cliId != null) {
            Usuario cliente = new Usuario();
            cliente.setId(cliId);
            cliente.setNombre(rs.getString("cli_nombre"));
            cliente.setRut(rs.getString("cli_rut"));
            cliente.setEmail(rs.getString("cli_email"));
            cliente.setPassword(rs.getString("cli_password"));
            String rol = rs.getString("cli_rol");
            cliente.setRol(rol != null ? RolUsuario.valueOf(rol) : null);
            cliente.setActivo(rs.getObject("cli_activo", Boolean.class));
            cliente.setIntentosFallidos(rs.getObject("cli_intentos_fallidos", Integer.class));
            cliente.setBloqueadoHasta(toLocalDateTime(rs, "cli_bloqueado_hasta"));
            c.setCliente(cliente);
        }

        Long srvId = rs.getObject("srv_id", Long.class);
        if (srvId != null) {
            ServicioReciclaje servicio = new ServicioReciclaje();
            servicio.setId(srvId);
            servicio.setNombre(rs.getString("srv_nombre"));
            servicio.setDescripcion(rs.getString("srv_descripcion"));
            servicio.setPrecioBase(rs.getBigDecimal("srv_precio_base"));
            servicio.setUnidadMedida(rs.getString("srv_unidad_medida"));
            String estSrv = rs.getString("srv_estado");
            servicio.setEstado(estSrv != null ? EstadoServicio.valueOf(estSrv) : null);
            servicio.setCobertura(rs.getString("srv_cobertura"));
            servicio.setFrecuenciasDisponibles(rs.getString("srv_frecuencias_disponibles"));
            Long catId = rs.getObject("cat_id", Long.class);
            if (catId != null) {
                CategoriaMaterial cat = new CategoriaMaterial();
                cat.setId(catId);
                cat.setNombre(rs.getString("cat_nombre"));
                cat.setDescripcion(rs.getString("cat_descripcion"));
                servicio.setCategoria(cat);
            }
            c.setServicio(servicio);
        }

        Long frmId = rs.getObject("frm_id", Long.class);
        if (frmId != null) {
            FormularioRecoleccion form = new FormularioRecoleccion();
            form.setId(frmId);
            form.setDireccionRetiro(rs.getString("frm_direccion_retiro"));
            form.setComuna(rs.getString("frm_comuna"));
            form.setFechaPreferida(toLocalDate(rs, "frm_fecha_preferida"));
            form.setFranjaHoraria(rs.getString("frm_franja_horaria"));
            form.setPesoEstimadoKg(rs.getObject("frm_peso_estimado_kg", Double.class));
            form.setObservaciones(rs.getString("frm_observaciones"));
            String freq = rs.getString("frm_frecuencia");
            form.setFrecuencia(freq != null ? Frecuencia.valueOf(freq) : null);
            c.setFormulario(form);
        }

        return c;
    }

    private static Timestamp toTimestamp(LocalDateTime value) {
        return value != null ? Timestamp.valueOf(value) : null;
    }

    private static Date toDate(LocalDate value) {
        return value != null ? Date.valueOf(value) : null;
    }

    private static LocalDateTime toLocalDateTime(ResultSet rs, String col) throws SQLException {
        Timestamp ts = rs.getTimestamp(col);
        return ts != null ? ts.toLocalDateTime() : null;
    }

    private static LocalDate toLocalDate(ResultSet rs, String col) throws SQLException {
        Date d = rs.getDate(col);
        return d != null ? d.toLocalDate() : null;
    }
}
