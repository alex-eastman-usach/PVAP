package com.example.demo.repository;

import com.example.demo.entity.CategoriaMaterial;
import com.example.demo.entity.EstadoServicio;
import com.example.demo.entity.ServicioReciclaje;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ServicioReciclajeRepository {
    private static final String BASE_SELECT = """
            SELECT s.id, s.nombre, s.descripcion, s.precio_base, s.unidad_medida,
                   s.estado, s.categoria_id, s.cobertura, s.frecuencias_disponibles,
                   c.id AS cat_id, c.nombre AS cat_nombre, c.descripcion AS cat_descripcion
            FROM servicio_reciclaje s
            LEFT JOIN categoria_material c ON s.categoria_id = c.id
            """;

    private final JdbcClient jdbc;

    public ServicioReciclajeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<ServicioReciclaje> findByEstado(EstadoServicio estado) {
        return jdbc.sql(BASE_SELECT + " WHERE s.estado = :estado ORDER BY s.id")
                .param("estado", estado != null ? estado.name() : null, Types.VARCHAR)
                .query(ServicioReciclajeRepository::mapRow)
                .list();
    }

    public Optional<ServicioReciclaje> findByNombre(String nombre) {
        return jdbc.sql(BASE_SELECT + " WHERE s.nombre = :nombre")
                .param("nombre", nombre, Types.VARCHAR)
                .query(ServicioReciclajeRepository::mapRow)
                .optional();
    }

    public List<ServicioReciclaje> findByCategoriaId(Long categoriaId) {
        return jdbc.sql(BASE_SELECT + " WHERE s.categoria_id = :categoriaId ORDER BY s.id")
                .param("categoriaId", categoriaId, Types.BIGINT)
                .query(ServicioReciclajeRepository::mapRow)
                .list();
    }

    public Optional<ServicioReciclaje> findById(Long id) {
        return jdbc.sql(BASE_SELECT + " WHERE s.id = :id")
                .param("id", id, Types.BIGINT)
                .query(ServicioReciclajeRepository::mapRow)
                .optional();
    }

    public List<ServicioReciclaje> findAll() {
        return jdbc.sql(BASE_SELECT + " ORDER BY s.id")
                .query(ServicioReciclajeRepository::mapRow)
                .list();
    }

    public ServicioReciclaje save(ServicioReciclaje servicio) {
        if (servicio.getId() == null) {
            Long id = bindParams(jdbc.sql("""
                    INSERT INTO servicio_reciclaje (
                        nombre, descripcion, precio_base, unidad_medida,
                        estado, categoria_id, cobertura, frecuencias_disponibles
                    ) VALUES (
                        :nombre, :descripcion, :precioBase, :unidadMedida,
                        :estado, :categoriaId, :cobertura, :frecuenciasDisponibles
                    )
                    RETURNING id
                    """), servicio)
                    .query(Long.class)
                    .single();
            servicio.setId(id);
            return servicio;
        }
        int filas = bindParams(jdbc.sql("""
                UPDATE servicio_reciclaje
                SET nombre = :nombre,
                    descripcion = :descripcion,
                    precio_base = :precioBase,
                    unidad_medida = :unidadMedida,
                    estado = :estado,
                    categoria_id = :categoriaId,
                    cobertura = :cobertura,
                    frecuencias_disponibles = :frecuenciasDisponibles
                WHERE id = :id
                """), servicio)
                .param("id", servicio.getId(), Types.BIGINT)
                .update();
        if (filas == 0) {
            throw new IllegalStateException("No existe ServicioReciclaje con id=" + servicio.getId());
        }
        return servicio;
    }

    public void deleteById(Long id) {
        jdbc.sql("DELETE FROM servicio_reciclaje WHERE id = :id")
                .param("id", id, Types.BIGINT)
                .update();
    }

    public void deleteAll() {
        jdbc.sql("DELETE FROM servicio_reciclaje").update();
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM servicio_reciclaje")
                .query(Long.class)
                .single();
    }

    private static JdbcClient.StatementSpec bindParams(JdbcClient.StatementSpec spec, ServicioReciclaje s) {
        return spec
                .param("nombre", s.getNombre(), Types.VARCHAR)
                .param("descripcion", s.getDescripcion(), Types.VARCHAR)
                .param("precioBase", s.getPrecioBase(), Types.NUMERIC)
                .param("unidadMedida", s.getUnidadMedida(), Types.VARCHAR)
                .param("estado", s.getEstado() != null ? s.getEstado().name() : null, Types.VARCHAR)
                .param("categoriaId", s.getCategoria() != null ? s.getCategoria().getId() : null, Types.BIGINT)
                .param("cobertura", s.getCobertura(), Types.VARCHAR)
                .param("frecuenciasDisponibles", s.getFrecuenciasDisponibles(), Types.VARCHAR);
    }

    private static ServicioReciclaje mapRow(ResultSet rs, int rowNum) throws SQLException {
        ServicioReciclaje s = new ServicioReciclaje();
        s.setId(rs.getObject("id", Long.class));
        s.setNombre(rs.getString("nombre"));
        s.setDescripcion(rs.getString("descripcion"));
        s.setPrecioBase(rs.getBigDecimal("precio_base"));
        s.setUnidadMedida(rs.getString("unidad_medida"));
        String estado = rs.getString("estado");
        s.setEstado(estado != null ? EstadoServicio.valueOf(estado) : null);
        s.setCobertura(rs.getString("cobertura"));
        s.setFrecuenciasDisponibles(rs.getString("frecuencias_disponibles"));

        Long catId = rs.getObject("cat_id", Long.class);
        if (catId != null) {
            CategoriaMaterial cat = new CategoriaMaterial();
            cat.setId(catId);
            cat.setNombre(rs.getString("cat_nombre"));
            cat.setDescripcion(rs.getString("cat_descripcion"));
            s.setCategoria(cat);
        }
        return s;
    }
}
