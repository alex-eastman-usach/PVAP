package com.example.demo.repository;

import com.example.demo.entity.FormularioRecoleccion;
import com.example.demo.entity.Frecuencia;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class FormularioRecoleccionRepository {
    private static final String BASE_SELECT = """
            SELECT id, direccion_retiro, comuna, fecha_preferida, franja_horaria,
                   peso_estimado_kg, observaciones, frecuencia
            FROM formulario_recoleccion
            """;

    private final JdbcClient jdbc;

    public FormularioRecoleccionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<FormularioRecoleccion> findById(Long id) {
        return jdbc.sql(BASE_SELECT + " WHERE id = :id")
                .param("id", id, Types.BIGINT)
                .query(FormularioRecoleccionRepository::mapRow)
                .optional();
    }

    public List<FormularioRecoleccion> findAll() {
        return jdbc.sql(BASE_SELECT + " ORDER BY id")
                .query(FormularioRecoleccionRepository::mapRow)
                .list();
    }

    public FormularioRecoleccion save(FormularioRecoleccion form) {
        if (form.getId() == null) {
            Long id = bindParams(jdbc.sql("""
                    INSERT INTO formulario_recoleccion (
                        direccion_retiro, comuna, fecha_preferida, franja_horaria,
                        peso_estimado_kg, observaciones, frecuencia
                    ) VALUES (
                        :direccionRetiro, :comuna, :fechaPreferida, :franjaHoraria,
                        :pesoEstimadoKg, :observaciones, :frecuencia
                    )
                    RETURNING id
                    """), form)
                    .query(Long.class)
                    .single();
            form.setId(id);
            return form;
        }
        int filas = bindParams(jdbc.sql("""
                UPDATE formulario_recoleccion
                SET direccion_retiro = :direccionRetiro,
                    comuna = :comuna,
                    fecha_preferida = :fechaPreferida,
                    franja_horaria = :franjaHoraria,
                    peso_estimado_kg = :pesoEstimadoKg,
                    observaciones = :observaciones,
                    frecuencia = :frecuencia
                WHERE id = :id
                """), form)
                .param("id", form.getId(), Types.BIGINT)
                .update();
        if (filas == 0) {
            throw new IllegalStateException("No existe FormularioRecoleccion con id=" + form.getId());
        }
        return form;
    }

    public void deleteById(Long id) {
        jdbc.sql("DELETE FROM formulario_recoleccion WHERE id = :id")
                .param("id", id, Types.BIGINT)
                .update();
    }

    public void deleteAll() {
        jdbc.sql("DELETE FROM formulario_recoleccion").update();
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM formulario_recoleccion")
                .query(Long.class)
                .single();
    }

    private static JdbcClient.StatementSpec bindParams(JdbcClient.StatementSpec spec, FormularioRecoleccion f) {
        return spec
                .param("direccionRetiro", f.getDireccionRetiro(), Types.VARCHAR)
                .param("comuna", f.getComuna(), Types.VARCHAR)
                .param("fechaPreferida", toDate(f.getFechaPreferida()), Types.DATE)
                .param("franjaHoraria", f.getFranjaHoraria(), Types.VARCHAR)
                .param("pesoEstimadoKg", f.getPesoEstimadoKg(), Types.DOUBLE)
                .param("observaciones", f.getObservaciones(), Types.VARCHAR)
                .param("frecuencia", f.getFrecuencia() != null ? f.getFrecuencia().name() : null, Types.VARCHAR);
    }

    private static FormularioRecoleccion mapRow(ResultSet rs, int rowNum) throws SQLException {
        FormularioRecoleccion f = new FormularioRecoleccion();
        f.setId(rs.getObject("id", Long.class));
        f.setDireccionRetiro(rs.getString("direccion_retiro"));
        f.setComuna(rs.getString("comuna"));
        Date fecha = rs.getDate("fecha_preferida");
        f.setFechaPreferida(fecha != null ? fecha.toLocalDate() : null);
        f.setFranjaHoraria(rs.getString("franja_horaria"));
        f.setPesoEstimadoKg(rs.getObject("peso_estimado_kg", Double.class));
        f.setObservaciones(rs.getString("observaciones"));
        String freq = rs.getString("frecuencia");
        f.setFrecuencia(freq != null ? Frecuencia.valueOf(freq) : null);
        return f;
    }

    private static Date toDate(LocalDate value) {
        return value != null ? Date.valueOf(value) : null;
    }
}
