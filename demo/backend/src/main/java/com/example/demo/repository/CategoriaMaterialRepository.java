package com.example.demo.repository;

import com.example.demo.entity.CategoriaMaterial;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CategoriaMaterialRepository {
    private static final String BASE_SELECT = """
            SELECT id, nombre, descripcion
            FROM categoria_material
            """;

    private final JdbcClient jdbc;

    public CategoriaMaterialRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<CategoriaMaterial> findByNombreIgnoreCase(String nombre) {
        return jdbc.sql(BASE_SELECT + " WHERE LOWER(nombre) = LOWER(:nombre)")
                .param("nombre", nombre, Types.VARCHAR)
                .query(CategoriaMaterialRepository::mapRow)
                .optional();
    }

    public Optional<CategoriaMaterial> findById(Long id) {
        return jdbc.sql(BASE_SELECT + " WHERE id = :id")
                .param("id", id, Types.BIGINT)
                .query(CategoriaMaterialRepository::mapRow)
                .optional();
    }

    public List<CategoriaMaterial> findAll() {
        return jdbc.sql(BASE_SELECT + " ORDER BY id")
                .query(CategoriaMaterialRepository::mapRow)
                .list();
    }

    public CategoriaMaterial save(CategoriaMaterial categoria) {
        if (categoria.getId() == null) {
            Long id = jdbc.sql("""
                    INSERT INTO categoria_material (nombre, descripcion)
                    VALUES (:nombre, :descripcion)
                    RETURNING id
                    """)
                    .param("nombre", categoria.getNombre(), Types.VARCHAR)
                    .param("descripcion", categoria.getDescripcion(), Types.VARCHAR)
                    .query(Long.class)
                    .single();
            categoria.setId(id);
            return categoria;
        }
        int filas = jdbc.sql("""
                UPDATE categoria_material
                SET nombre = :nombre, descripcion = :descripcion
                WHERE id = :id
                """)
                .param("nombre", categoria.getNombre(), Types.VARCHAR)
                .param("descripcion", categoria.getDescripcion(), Types.VARCHAR)
                .param("id", categoria.getId(), Types.BIGINT)
                .update();
        if (filas == 0) {
            throw new IllegalStateException("No existe CategoriaMaterial con id=" + categoria.getId());
        }
        return categoria;
    }

    public void deleteById(Long id) {
        jdbc.sql("DELETE FROM categoria_material WHERE id = :id")
                .param("id", id, Types.BIGINT)
                .update();
    }

    public void deleteAll() {
        jdbc.sql("DELETE FROM categoria_material").update();
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM categoria_material")
                .query(Long.class)
                .single();
    }

    private static CategoriaMaterial mapRow(ResultSet rs, int rowNum) throws SQLException {
        CategoriaMaterial c = new CategoriaMaterial();
        c.setId(rs.getObject("id", Long.class));
        c.setNombre(rs.getString("nombre"));
        c.setDescripcion(rs.getString("descripcion"));
        return c;
    }
}
