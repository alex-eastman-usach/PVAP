package com.example.demo.repository;

import com.example.demo.entity.MovimientoDeuda;
import com.example.demo.entity.TipoMovimientoDeuda;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class MovimientoDeudaRepository {
    private static final String BASE_SELECT = """
            SELECT id, usuario_id, contrato_id, tipo, monto, saldo_resultante, detalle, fecha
            FROM movimiento_deuda
            """;

    private final JdbcClient jdbc;

    public MovimientoDeudaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<MovimientoDeuda> findByUsuarioIdOrderByIdDesc(Long usuarioId) {
        return jdbc.sql(BASE_SELECT + " WHERE usuario_id = :usuarioId ORDER BY id DESC")
                .param("usuarioId", usuarioId, Types.BIGINT)
                .query(MovimientoDeudaRepository::mapRow)
                .list();
    }

    public MovimientoDeuda save(MovimientoDeuda movimiento) {
        if (movimiento.getId() != null) {
            throw new IllegalStateException("Los movimientos de deuda son inmutables");
        }
        LocalDateTime fecha = movimiento.getFecha() != null ? movimiento.getFecha() : LocalDateTime.now();
        Long id = jdbc.sql("""
                INSERT INTO movimiento_deuda (
                    usuario_id, contrato_id, tipo, monto, saldo_resultante, detalle, fecha
                ) VALUES (
                    :usuarioId, :contratoId, :tipo, :monto, :saldoResultante, :detalle, :fecha
                )
                RETURNING id
                """)
                .param("usuarioId", movimiento.getUsuarioId(), Types.BIGINT)
                .param("contratoId", movimiento.getContratoId(), Types.BIGINT)
                .param("tipo", movimiento.getTipo() != null ? movimiento.getTipo().name() : null, Types.VARCHAR)
                .param("monto", movimiento.getMonto(), Types.NUMERIC)
                .param("saldoResultante", movimiento.getSaldoResultante(), Types.NUMERIC)
                .param("detalle", movimiento.getDetalle(), Types.VARCHAR)
                .param("fecha", Timestamp.valueOf(fecha), Types.TIMESTAMP)
                .query(Long.class)
                .single();
        movimiento.setId(id);
        movimiento.setFecha(fecha);
        return movimiento;
    }

    public void deleteAll() {
        jdbc.sql("DELETE FROM movimiento_deuda").update();
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM movimiento_deuda")
                .query(Long.class)
                .single();
    }

    private static MovimientoDeuda mapRow(ResultSet rs, int rowNum) throws SQLException {
        String tipo = rs.getString("tipo");
        Timestamp fecha = rs.getTimestamp("fecha");
        return new MovimientoDeuda(
                rs.getObject("id", Long.class),
                rs.getObject("usuario_id", Long.class),
                rs.getObject("contrato_id", Long.class),
                tipo != null ? TipoMovimientoDeuda.valueOf(tipo) : null,
                rs.getBigDecimal("monto"),
                rs.getBigDecimal("saldo_resultante"),
                rs.getString("detalle"),
                fecha != null ? fecha.toLocalDateTime() : null
        );
    }
}
