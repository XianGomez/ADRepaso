package org.example.biblioteca.repository;

import org.example.biblioteca.Database.Database;
import org.example.biblioteca.model.Autor;
import org.example.biblioteca.model.Libros;

import java.sql.*;
import java.util.List;

public class LibrosRepository {

    private Database db;

    public LibrosRepository() {
        this.db = new Database();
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
