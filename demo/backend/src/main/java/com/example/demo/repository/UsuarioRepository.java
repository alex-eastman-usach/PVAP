package com.example.demo.repository;

import com.example.demo.entity.RolUsuario;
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
public class UsuarioRepository {
    private static final String BASE_SELECT = """
            SELECT id, nombre, rut, email, password, rol, activo,
                   intentos_fallidos, bloqueado_hasta
            FROM usuario
            """;

    private final JdbcClient jdbc;

    public UsuarioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Usuario> findByEmail(String email) {
        return jdbc.sql(BASE_SELECT + " WHERE email = :email")
                .param("email", email, Types.VARCHAR)
                .query(UsuarioRepository::mapRow)
                .optional();
    }

    public Optional<Usuario> findByEmailIgnoreCase(String email) {
        return jdbc.sql(BASE_SELECT + " WHERE LOWER(email) = LOWER(:email)")
                .param("email", email, Types.VARCHAR)
                .query(UsuarioRepository::mapRow)
                .optional();
    }

    public Optional<Usuario> bloquearPorEmail(String email) {
        return jdbc.sql(BASE_SELECT + " WHERE LOWER(email) = LOWER(:email) FOR UPDATE")
                .param("email", email, Types.VARCHAR)
                .query(UsuarioRepository::mapRow)
                .optional();
    }

    public Optional<Usuario> findByRut(String rut) {
        return jdbc.sql(BASE_SELECT + " WHERE rut = :rut")
                .param("rut", rut, Types.VARCHAR)
                .query(UsuarioRepository::mapRow)
                .optional();
    }

    public Optional<Usuario> findById(Long id) {
        return jdbc.sql(BASE_SELECT + " WHERE id = :id")
                .param("id", id, Types.BIGINT)
                .query(UsuarioRepository::mapRow)
                .optional();
    }

    public List<Usuario> findAll() {
        return jdbc.sql(BASE_SELECT + " ORDER BY id")
                .query(UsuarioRepository::mapRow)
                .list();
    }

    public Usuario save(Usuario usuario) {
        if (usuario.getId() == null) {
            Long id = bindParams(jdbc.sql("""
                    INSERT INTO usuario (
                        nombre, rut, email, password, rol, activo,
                        intentos_fallidos, bloqueado_hasta
                    ) VALUES (
                        :nombre, :rut, :email, :password, :rol, :activo,
                        :intentosFallidos, :bloqueadoHasta
                    )
                    RETURNING id
                    """), usuario)
                    .query(Long.class)
                    .single();
            usuario.setId(id);
            return usuario;
        }
        int filas = bindParams(jdbc.sql("""
                UPDATE usuario
                SET nombre = :nombre,
                    rut = :rut,
                    email = :email,
                    password = :password,
                    rol = :rol,
                    activo = :activo,
                    intentos_fallidos = :intentosFallidos,
                    bloqueado_hasta = :bloqueadoHasta
                WHERE id = :id
                """), usuario)
                .param("id", usuario.getId(), Types.BIGINT)
                .update();
        if (filas == 0) {
            throw new IllegalStateException("No existe Usuario con id=" + usuario.getId());
        }
        return usuario;
    }

    public void deleteById(Long id) {
        jdbc.sql("DELETE FROM usuario WHERE id = :id")
                .param("id", id, Types.BIGINT)
                .update();
    }

    public void deleteAll() {
        jdbc.sql("DELETE FROM usuario").update();
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM usuario")
                .query(Long.class)
                .single();
    }

    private static JdbcClient.StatementSpec bindParams(JdbcClient.StatementSpec spec, Usuario u) {
        return spec
                .param("nombre", u.getNombre(), Types.VARCHAR)
                .param("rut", u.getRut(), Types.VARCHAR)
                .param("email", u.getEmail(), Types.VARCHAR)
                .param("password", u.getPassword(), Types.VARCHAR)
                .param("rol", u.getRol() != null ? u.getRol().name() : null, Types.VARCHAR)
                .param("activo", u.getActivo(), Types.BOOLEAN)
                .param("intentosFallidos", u.getIntentosFallidos(), Types.INTEGER)
                .param("bloqueadoHasta", toTimestamp(u.getBloqueadoHasta()), Types.TIMESTAMP);
    }

    private static Usuario mapRow(ResultSet rs, int rowNum) throws SQLException {
        Usuario u = new Usuario();
        u.setId(rs.getObject("id", Long.class));
        u.setNombre(rs.getString("nombre"));
        u.setRut(rs.getString("rut"));
        u.setEmail(rs.getString("email"));
        u.setPassword(rs.getString("password"));
        String rol = rs.getString("rol");
        u.setRol(rol != null ? RolUsuario.valueOf(rol) : null);
        u.setActivo(rs.getObject("activo", Boolean.class));
        u.setIntentosFallidos(rs.getObject("intentos_fallidos", Integer.class));
        Timestamp bloqueado = rs.getTimestamp("bloqueado_hasta");
        u.setBloqueadoHasta(bloqueado != null ? bloqueado.toLocalDateTime() : null);
        return u;
    }

    private static Timestamp toTimestamp(LocalDateTime value) {
        return value != null ? Timestamp.valueOf(value) : null;
    }
}
