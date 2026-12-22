package com.example.demo.repository;

import com.example.demo.entity.ContratoServicio;
import com.example.demo.entity.DocumentoTributarioSimulado;
import com.example.demo.entity.EstadoContrato;
import com.example.demo.entity.TipoDocumento;
import com.example.demo.entity.Usuario;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DocumentoTributarioSimuladoRepository {
    private static final String BASE_SELECT = """
            SELECT d.id, d.folio_simulado, d.tipo_documento, d.fecha_emision,
                   d.monto_neto, d.iva, d.monto_total, d.rut_receptor,
                   d.razon_social_receptor, d.estado_sii_simulado, d.giro,
                   d.intentos, d.detalle_recepcion, d.contrato_id,
                   c.id AS con_id, c.codigo_seguimiento AS con_codigo_seguimiento,
                   c.estado AS con_estado, c.monto_total AS con_monto_total,
                   c.cliente_id AS con_cliente_id
            FROM documento_tributario_simulado d
            LEFT JOIN contrato_servicio c ON d.contrato_id = c.id
            """;

    private final JdbcClient jdbc;

    public DocumentoTributarioSimuladoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<DocumentoTributarioSimulado> findByContratoId(Long contratoId) {
        return jdbc.sql(BASE_SELECT + " WHERE d.contrato_id = :contratoId")
                .param("contratoId", contratoId, Types.BIGINT)
                .query(DocumentoTributarioSimuladoRepository::mapRow)
                .optional();
    }

    public Optional<DocumentoTributarioSimulado> findById(Long id) {
        return jdbc.sql(BASE_SELECT + " WHERE d.id = :id")
                .param("id", id, Types.BIGINT)
                .query(DocumentoTributarioSimuladoRepository::mapRow)
                .optional();
    }

    public List<DocumentoTributarioSimulado> findAll() {
        return jdbc.sql(BASE_SELECT + " ORDER BY d.id")
                .query(DocumentoTributarioSimuladoRepository::mapRow)
                .list();
    }

    public DocumentoTributarioSimulado save(DocumentoTributarioSimulado doc) {
        if (doc.getId() == null) {
            Long id = bindParams(jdbc.sql("""
                    INSERT INTO documento_tributario_simulado (
                        folio_simulado, tipo_documento, fecha_emision, monto_neto,
                        iva, monto_total, rut_receptor, razon_social_receptor,
                        estado_sii_simulado, giro, intentos, detalle_recepcion,
                        contrato_id
                    ) VALUES (
                        :folioSimulado, :tipoDocumento, :fechaEmision, :montoNeto,
                        :iva, :montoTotal, :rutReceptor, :razonSocialReceptor,
                        :estadoSiiSimulado, :giro, :intentos, :detalleRecepcion,
                        :contratoId
                    )
                    RETURNING id
                    """), doc)
                    .query(Long.class)
                    .single();
            doc.setId(id);
            return doc;
        }
        int filas = bindParams(jdbc.sql("""
                UPDATE documento_tributario_simulado
                SET folio_simulado = :folioSimulado,
                    tipo_documento = :tipoDocumento,
                    fecha_emision = :fechaEmision,
                    monto_neto = :montoNeto,
                    iva = :iva,
                    monto_total = :montoTotal,
                    rut_receptor = :rutReceptor,
                    razon_social_receptor = :razonSocialReceptor,
                    estado_sii_simulado = :estadoSiiSimulado,
                    giro = :giro,
                    intentos = :intentos,
                    detalle_recepcion = :detalleRecepcion,
                    contrato_id = :contratoId
                WHERE id = :id
                """), doc)
                .param("id", doc.getId(), Types.BIGINT)
                .update();
        if (filas == 0) {
            throw new IllegalStateException("No existe DocumentoTributarioSimulado con id=" + doc.getId());
        }
        return doc;
    }

    public void deleteById(Long id) {
        jdbc.sql("DELETE FROM documento_tributario_simulado WHERE id = :id")
                .param("id", id, Types.BIGINT)
                .update();
    }

    public void deleteAll() {
        jdbc.sql("DELETE FROM documento_tributario_simulado").update();
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM documento_tributario_simulado")
                .query(Long.class)
                .single();
    }

    private static JdbcClient.StatementSpec bindParams(JdbcClient.StatementSpec spec, DocumentoTributarioSimulado d) {
        return spec
                .param("folioSimulado", d.getFolioSimulado(), Types.VARCHAR)
                .param("tipoDocumento", d.getTipoDocumento() != null ? d.getTipoDocumento().name() : null, Types.VARCHAR)
                .param("fechaEmision", toTimestamp(d.getFechaEmision()), Types.TIMESTAMP)
                .param("montoNeto", d.getMontoNeto(), Types.NUMERIC)
                .param("iva", d.getIva(), Types.NUMERIC)
                .param("montoTotal", d.getMontoTotal(), Types.NUMERIC)
                .param("rutReceptor", d.getRutReceptor(), Types.VARCHAR)
                .param("razonSocialReceptor", d.getRazonSocialReceptor(), Types.VARCHAR)
                .param("estadoSiiSimulado", d.getEstadoSiiSimulado(), Types.VARCHAR)
                .param("giro", d.getGiro(), Types.VARCHAR)
                .param("intentos", d.getIntentos(), Types.INTEGER)
                .param("detalleRecepcion", d.getDetalleRecepcion(), Types.VARCHAR)
                .param("contratoId", d.getContrato() != null ? d.getContrato().getId() : null, Types.BIGINT);
    }

    private static DocumentoTributarioSimulado mapRow(ResultSet rs, int rowNum) throws SQLException {
        DocumentoTributarioSimulado d = new DocumentoTributarioSimulado();
        d.setId(rs.getObject("id", Long.class));
        d.setFolioSimulado(rs.getString("folio_simulado"));
        String tipo = rs.getString("tipo_documento");
        d.setTipoDocumento(tipo != null ? TipoDocumento.valueOf(tipo) : null);
        Timestamp emision = rs.getTimestamp("fecha_emision");
        d.setFechaEmision(emision != null ? emision.toLocalDateTime() : null);
        d.setMontoNeto(rs.getBigDecimal("monto_neto"));
        d.setIva(rs.getBigDecimal("iva"));
        d.setMontoTotal(rs.getBigDecimal("monto_total"));
        d.setRutReceptor(rs.getString("rut_receptor"));
        d.setRazonSocialReceptor(rs.getString("razon_social_receptor"));
        d.setEstadoSiiSimulado(rs.getString("estado_sii_simulado"));
        d.setGiro(rs.getString("giro"));
        d.setIntentos(rs.getObject("intentos", Integer.class));
        d.setDetalleRecepcion(rs.getString("detalle_recepcion"));

        Long conId = rs.getObject("con_id", Long.class);
        if (conId != null) {
            ContratoServicio contrato = new ContratoServicio();
            contrato.setId(conId);
            contrato.setCodigoSeguimiento(rs.getString("con_codigo_seguimiento"));
            String estado = rs.getString("con_estado");
            contrato.setEstado(estado != null ? EstadoContrato.valueOf(estado) : null);
            contrato.setMontoTotal(rs.getBigDecimal("con_monto_total"));
            Long cliId = rs.getObject("con_cliente_id", Long.class);
            if (cliId != null) {
                Usuario cliente = new Usuario();
                cliente.setId(cliId);
                contrato.setCliente(cliente);
            }
            d.setContrato(contrato);
        }
        return d;
    }

    private static Timestamp toTimestamp(LocalDateTime value) {
        return value != null ? Timestamp.valueOf(value) : null;
    }
}
