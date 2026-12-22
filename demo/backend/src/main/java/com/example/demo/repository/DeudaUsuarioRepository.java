package com.example.demo.repository;

import com.example.demo.entity.DeudaUsuario;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DeudaUsuarioRepository {
    private static final String BASE_SELECT = """
            SELECT usuario_id, saldo_pendiente, actualizado_en
            FROM deuda_usuario
            """;

    private final JdbcClient jdbc;

    public DeudaUsuarioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<DeudaUsuario> findByUsuarioId(Long usuarioId) {
        return jdbc.sql(BASE_SELECT + " WHERE usuario_id = :usuarioId")
                .param("usuarioId", usuarioId, Types.BIGINT)
                .query(DeudaUsuarioRepository::mapRow)
                .optional();
    }

    public DeudaUsuario bloquearOCrear(Long usuarioId) {
        jdbc.sql("""
                INSERT INTO deuda_usuario (usuario_id, saldo_pendiente, actualizado_en)
                VALUES (:usuarioId, 0, CURRENT_TIMESTAMP)
                ON CONFLICT (usuario_id) DO NOTHING
                """)
                .param("usuarioId", usuarioId, Types.BIGINT)
                .update();
        return jdbc.sql(BASE_SELECT + " WHERE usuario_id = :usuarioId FOR UPDATE")
                .param("usuarioId", usuarioId, Types.BIGINT)
                .query(DeudaUsuarioRepository::mapRow)
                .single();
    }

    public DeudaUsuario actualizarSaldo(Long usuarioId, BigDecimal saldoPendiente, LocalDateTime actualizadoEn) {
        int filas = jdbc.sql("""
                UPDATE deuda_usuario
                SET saldo_pendiente = :saldoPendiente,
                    actualizado_en = :actualizadoEn
                WHERE usuario_id = :usuarioId
                """)
                .param("saldoPendiente", saldoPendiente, Types.NUMERIC)
                .param("actualizadoEn", Timestamp.valueOf(actualizadoEn), Types.TIMESTAMP)
                .param("usuarioId", usuarioId, Types.BIGINT)
                .update();
        if (filas == 0) {
            throw new IllegalStateException("No existe DeudaUsuario para usuario_id=" + usuarioId);
        }
        return new DeudaUsuario(usuarioId, saldoPendiente, actualizadoEn);
    }

    public void deleteAll() {
        jdbc.sql("DELETE FROM deuda_usuario").update();
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM deuda_usuario")
                .query(Long.class)
                .single();
    }

    private static DeudaUsuario mapRow(ResultSet rs, int rowNum) throws SQLException {
        Timestamp actualizado = rs.getTimestamp("actualizado_en");
        return new DeudaUsuario(
                rs.getObject("usuario_id", Long.class),
                rs.getBigDecimal("saldo_pendiente"),
                actualizado != null ? actualizado.toLocalDateTime() : null
        );
    }
}
