package org.example.biblioteca.repository;

import org.example.biblioteca.Database.Database;
import org.example.biblioteca.model.Autor;
import org.example.biblioteca.model.Libros;

import java.sql.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class LibrosRepository {

    private Database db;

    public LibrosRepository() {
        this.db = new Database();
    }

    public Libros save(Libros libro) {
        if (libro == null) throw new IllegalArgumentException("El libro es obligatorio");
        guardarLibros(Collections.singletonList(libro));
        return libro;
    }

    public List<Libros> findAll() {
        String sql = "SELECT l.*, a.nombre AS autor_nombre FROM libros l " +
                "LEFT JOIN autores a ON l.autor_id = a.id";
        List<Libros> libros = new ArrayList<>();

        try (Connection connection = db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultado = statement.executeQuery()) {
            while (resultado.next()) libros.add(mapearLibro(resultado));
            return libros;
        } catch (SQLException e) {
            throw new RuntimeException("No se pudieron consultar los libros", e);
        }
    }

    public Optional<Libros> findById(String isbn) {
        String sql = "SELECT l.*, a.nombre AS autor_nombre FROM libros l " +
                "LEFT JOIN autores a ON l.autor_id = a.id WHERE l.isbn = ?";

        try (Connection connection = db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, validarIsbn(isbn));
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next()
                        ? Optional.of(mapearLibro(resultado))
                        : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("No se pudo buscar el libro con ISBN " + isbn, e);
        }
    }

    public boolean update(Libros libro) {
        if (libro == null) throw new IllegalArgumentException("El libro es obligatorio");
        String isbn = validarIsbn(libro.getIsbn());
        String comprobarLibro = "SELECT 1 FROM libros WHERE isbn = ?";
        String actualizarLibro = "UPDATE libros SET titulo = ?, autor_id = ?, anio_publicacion = ?, " +
                "paginas = ?, precio = ?, disponible = ?, fecha_alta = ? WHERE isbn = ?";

        try (Connection connection = db.getConnection()) {
            boolean autoCommitOriginal = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement buscar = connection.prepareStatement(comprobarLibro);
                 PreparedStatement buscarAutor = connection.prepareStatement("SELECT id FROM autores WHERE nombre = ?");
                 PreparedStatement crearAutor = connection.prepareStatement(
                         "INSERT INTO autores (nombre) VALUES (?)", Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement actualizar = connection.prepareStatement(actualizarLibro)) {
                buscar.setString(1, isbn);
                try (ResultSet resultado = buscar.executeQuery()) {
                    if (!resultado.next()) {
                        connection.rollback();
                        return false;
                    }
                }

                Integer autorId = obtenerOCrearAutor(libro.getAutor(), buscarAutor, crearAutor);
                actualizar.setString(1, libro.getTitulo());
                if (autorId == null) actualizar.setNull(2, Types.INTEGER);
                else actualizar.setInt(2, autorId);
                actualizar.setInt(3, libro.getAnioPublicacion());
                actualizar.setInt(4, libro.getPaginas());
                if (libro.getPrecio() == null) actualizar.setNull(5, Types.DECIMAL);
                else actualizar.setBigDecimal(5, libro.getPrecio());
                actualizar.setBoolean(6, libro.isDisponible());
                if (libro.getFechaAlta() == null) actualizar.setNull(7, Types.DATE);
                else actualizar.setDate(7, Date.valueOf(libro.getFechaAlta()));
                actualizar.setString(8, isbn);
                actualizar.executeUpdate();
                connection.commit();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("No se pudo actualizar el libro con ISBN " + isbn, e);
        }
    }

    public boolean deleteById(String isbn) {
        String sql = "DELETE FROM libros WHERE isbn = ?";
        try (Connection connection = db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, validarIsbn(isbn));
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("No se pudo eliminar el libro con ISBN " + isbn, e);
        }
    }

    public void guardarLibros(List<Libros> libros) {
        String insertarAutor = "INSERT INTO autores (nombre) VALUES (?)";
        String buscarAutor = "SELECT id FROM autores WHERE nombre = ?";
        String insertarLibro = "INSERT INTO libros (isbn, titulo, autor_id, anio_publicacion, paginas, precio, disponible, fecha_alta) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE titulo = VALUES(titulo), autor_id = VALUES(autor_id), " +
                "anio_publicacion = VALUES(anio_publicacion), paginas = VALUES(paginas), " +
                "precio = VALUES(precio), disponible = VALUES(disponible), fecha_alta = VALUES(fecha_alta)";

        try (Connection connection = db.getConnection()) {
            asegurarIsbnUnico(connection);
            boolean autoCommitOriginal = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement buscar = connection.prepareStatement(buscarAutor);
                 PreparedStatement crearAutor = connection.prepareStatement(insertarAutor, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement crearLibro = connection.prepareStatement(insertarLibro)) {
                for (Libros libro : libros) {
                    if (libro.getIsbn() == null || libro.getIsbn().trim().isEmpty()) {
                        throw new SQLException("No se puede guardar un libro sin ISBN");
                    }
                    String isbn = libro.getIsbn().trim();

                    Integer autorId = obtenerOCrearAutor(libro.getAutor(), buscar, crearAutor);
                    crearLibro.setString(1, isbn);
                    crearLibro.setString(2, libro.getTitulo());
                    if (autorId == null) crearLibro.setNull(3, Types.INTEGER);
                    else crearLibro.setInt(3, autorId);
                    crearLibro.setInt(4, libro.getAnioPublicacion());
                    crearLibro.setInt(5, libro.getPaginas());
                    crearLibro.setBigDecimal(6, libro.getPrecio());
                    crearLibro.setBoolean(7, libro.isDisponible());
                    if (libro.getFechaAlta() == null) crearLibro.setNull(8, Types.DATE);
                    else crearLibro.setDate(8, Date.valueOf(libro.getFechaAlta()));
                    crearLibro.executeUpdate();
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("No se pudieron guardar los libros", e);
        }
    }

    private Libros mapearLibro(ResultSet resultado) throws SQLException {
        String nombreAutor = resultado.getString("autor_nombre");
        Autor autor = nombreAutor == null ? null : new Autor(nombreAutor, null, 0);
        Date fechaAlta = resultado.getDate("fecha_alta");

        return new Libros(
                resultado.getString("isbn"),
                resultado.getString("titulo"),
                autor,
                Collections.emptyList(),
                resultado.getInt("anio_publicacion"),
                resultado.getInt("paginas"),
                resultado.getBigDecimal("precio"),
                resultado.getBoolean("disponible"),
                fechaAlta == null ? null : fechaAlta.toLocalDate(),
                null);
    }

    private String validarIsbn(String isbn) {
        if (isbn == null || isbn.trim().isEmpty()) {
            throw new IllegalArgumentException("El ISBN es obligatorio");
        }
        return isbn.trim();
    }

    private void asegurarIsbnUnico(Connection connection) throws SQLException {
        String comprobarIndice = "SELECT 1 FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = 'libros' AND non_unique = 0 " +
                "GROUP BY index_name HAVING COUNT(*) = 1 AND MAX(column_name) = 'isbn' LIMIT 1";

        try (Statement statement = connection.createStatement();
             ResultSet resultado = statement.executeQuery(comprobarIndice)) {
            if (resultado.next()) return;
        }

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE UNIQUE INDEX uq_libros_isbn ON libros (isbn)");
        } catch (SQLException e) {
            throw new SQLException("No se pudo crear el índice único; comprueba que no haya ISBN duplicados.", e);
        }
    }

    private Integer obtenerOCrearAutor(Autor autor, PreparedStatement buscar, PreparedStatement crear) throws SQLException {
        if (autor == null) return null;

        buscar.setString(1, autor.getNombre());
        try (ResultSet resultado = buscar.executeQuery()) {
            if (resultado.next()) return resultado.getInt("id");
        }

        crear.setString(1, autor.getNombre());
        crear.executeUpdate();
        try (ResultSet claves = crear.getGeneratedKeys()) {
            if (claves.next()) return claves.getInt(1);
        }
        throw new SQLException("La base de datos no devolvió el ID del autor " + autor.getNombre());
    }
}
