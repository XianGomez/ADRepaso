# Biblioteca JDBC + Jackson

Proyecto de práctica: leer un JSON con Jackson, modelarlo en Java, persistirlo en una base de datos relacional con JDBC y trabajar con esos datos.

- **Java 17**, **Maven**
- **H2** (RDBMS embebido, no hay que instalar nada)
- **Jackson** (`databind` + `jsr310` para fechas)

## Cómo ejecutar

```bash
mvn compile exec:java
```

Los datos de partida están en `src/main/resources/data/libros.json` (12 libros).
**No modifiques el JSON**: está pensado con trampas a propósito (ver "Pistas").

## Estructura obligatoria

Todo dentro de `src/main/java/com/ejemplo/biblioteca/`:

```
data/        -> lectura del JSON con Jackson (p. ej. LibroJsonReader) y exportación
database/    -> conexión JDBC y creación del esquema (Conexion, InicializadorBD)
model/       -> POJOs: Biblioteca, Libro, Autor
repository/  -> acceso a datos con JDBC (AutorRepository, LibroRepository, ...)
service/     -> lógica de negocio que usa los repositorios (BibliotecaService)
Main.java    -> punto de entrada
```

Regla de dependencias: `Main → service → repository → database`; `model` lo usan todos; `data` lo usan `Main`/`service` para leer y exportar JSON. Un repositorio nunca llama a un servicio.

---

## Fase 1 · Modelo y lectura con Jackson

1. Analiza `libros.json` y crea las clases del paquete `model`: `Biblioteca`, `Libro`, `Autor`. La lectura va en el paquete `data`.
2. Usa `LocalDate` para fechas y `BigDecimal` para el precio.
3. Configura un `ObjectMapper` (con el módulo `JavaTimeModule`) y lee el fichero **desde el classpath** (`getResourceAsStream`).
4. Imprime el nombre de la biblioteca y el número de libros leídos.
5. El libro "Ficciones" trae un campo `edicion` que tu modelo no tiene. Haz que la lectura **no falle** por eso, de dos formas distintas (anotación y configuración del mapper), y explica en un comentario cuál prefieres.

**Criterio de hecho:** `Main` imprime `12 libros leídos` y ningún autor/fecha sale como `null` por error.

## Fase 2 · Conexión y esquema (JDBC + RDBMS)

1. Crea `database/Conexion` que devuelva una `Connection` a H2 en **fichero** (`jdbc:h2:./storage/biblioteca`), no en memoria.
2. Diseña un esquema **normalizado**:
   - `autor` (id, nombre, nacionalidad, anio_nacimiento)
   - `libro` (isbn, titulo, autor_id, anio_publicacion, paginas, precio, disponible, fecha_alta)
   - `genero` (id, nombre) y tabla intermedia `libro_genero` (relación N:M)
3. Define claves primarias, foráneas y restricciones (`NOT NULL`, `UNIQUE` donde toque).
4. Crea las tablas con `CREATE TABLE IF NOT EXISTS` al arrancar.
5. Usa `try-with-resources` para cerrar siempre conexiones, statements y result sets.

## Fase 3 · Persistencia

1. Crea en `repository` `AutorRepository`, `LibroRepository` (y `GeneroRepository` si lo necesitas) con `PreparedStatement`. **Nada de concatenar strings en el SQL.**
2. Inserta todo el contenido del JSON:
   - Un autor que aparece en varios libros debe guardarse **una sola vez**.
   - Un libro sin autor o sin precio debe poder guardarse (decide qué columnas aceptan `NULL`).
   - Todo el volcado debe ir en **una transacción**: si falla un libro, no queda nada a medias (`setAutoCommit(false)`, `commit`, `rollback`).
3. Ejecutar el programa dos veces no debe duplicar datos ni lanzar error por claves repetidas.

## Fase 4 · Operaciones sobre los datos

Las consultas SQL van en los repositorios; `BibliotecaService` las expone (y gestiona las transacciones). Muéstralas desde `Main`:

1. Listar todos los libros con el nombre de su autor (`JOIN`).
2. Buscar libros por género.
3. Buscar libros cuyo título contenga un texto (sin distinguir mayúsculas).
4. Obtener los libros **disponibles** publicados después de un año dado.
5. Número de libros por autor, ordenado de mayor a menor (`GROUP BY`).
6. Precio medio por género.
7. Marcar un libro como **no disponible** (`UPDATE`) a partir de su ISBN, indicando si existía.
8. Eliminar un libro por ISBN, limpiando también sus filas en `libro_genero`.
9. Insertar un libro nuevo creado a mano en Java (no desde el JSON).

## Fase 5 · De la base de datos a JSON

1. Escribe un método que consulte los libros disponibles y los **exporte a `disponibles.json`** con Jackson, con formato legible (pretty print).
2. Haz que `Autor` se serialice sin el campo `nacionalidad` cuando sea `null` (`@JsonInclude`).
3. Cambia el nombre del campo `anioPublicacion` a `anio_publicacion` **solo en la exportación** usando una anotación, sin tocar el modelo de lectura (pista: piensa en `@JsonProperty`, `@JsonAlias` o un DTO).

## Pistas sobre las trampas del JSON

| Dónde | Qué pasa | Qué te obliga a resolver |
|---|---|---|
| "Ficciones" | Campo `edicion` desconocido | Configuración de Jackson ante propiedades no mapeadas |
| Dos libros de García Márquez, Borges, Zafón | Autor repetido | Normalización y evitar duplicados |
| "Poemas de juventud" | `precio: null` | `BigDecimal` nulo, columna anulable |
| "Libro sin autor conocido" | `autor: null`, `generos: []` | FK anulable, lista vacía |
| `fechaAlta` | String `"2023-03-15"` | `LocalDate` y `JavaTimeModule` |

## Entrega / autocomprobación

Cuando termines, comprueba que:

- [ ] `mvn compile exec:java` funciona desde cero (borra la carpeta `storage/`).
- [ ] La base queda con **8 autores** y **12 libros**.
- [ ] Ejecutarlo dos veces seguidas no cambia esos números.
- [ ] No hay ningún `Connection`/`Statement` sin cerrar.
- [ ] Respetas la estructura de paquetes y las reglas de dependencias.

---

## Chuleta de examen: patrones reutilizables

Los ejemplos usan los nombres actuales del proyecto (`Libros`, `libros`, `autores`).
Adapta nombres de tablas y columnas al esquema que te den en el examen.
Son fragmentos para adaptar dentro de métodos, no clases completas; asumen
imports de `java.sql.*` y las variables indicadas en cada ejemplo.

### JDBC: abrir una conexión

El bloque `try (Connection ...)` va dentro del método del **repositorio** que
realiza la consulta o escritura; las operaciones JDBC van dentro del `try`.
En este proyecto, usa `db.getConnection()` para obtenerla:

```java
String sql = "SELECT isbn, titulo FROM libros";
try (Connection connection = db.getConnection();
     PreparedStatement statement = connection.prepareStatement(sql);
     ResultSet resultado = statement.executeQuery()) {
    while (resultado.next()) {
        System.out.println(resultado.getString("titulo"));
    }
} catch (SQLException e) {
    throw new RuntimeException("No se pudieron consultar los libros", e);
}
```

`Database.getConnection()` abre y devuelve la conexión; no la cierres con
`try-with-resources` dentro de ese método. El repositorio es quien la cierra
cuando termina de usarla. No pongas este bloque en `App` ni en el servicio.

No escribas el usuario ni la contraseña dentro de la URL o el código fuente.
Para seguir el patrón de un archivo de configuración, crea `config.properties`
en la raíz del proyecto:

```properties
db.url=jdbc:mysql://localhost:3306/biblioteca
db.user=root
db.password=tu_contraseña
```

En `Database`, carga el archivo con `Properties` y pásale los valores a JDBC:

```java
private Properties cargarConfiguracion() {
    Properties propiedades = new Properties();
    try (InputStream input = new FileInputStream("config.properties")) {
        propiedades.load(input);
    } catch (IOException e) {
        throw new IllegalStateException("No se pudo leer config.properties", e);
    }
    return propiedades;
}

private String propiedadObligatoria(Properties propiedades, String nombre) {
    String valor = propiedades.getProperty(nombre);
    if (valor == null || valor.trim().isEmpty()) {
        throw new IllegalStateException("Falta configurar la propiedad " + nombre);
    }
    return valor;
}

public Connection getConnection() {
    Properties propiedades = cargarConfiguracion();
    String url = propiedadObligatoria(propiedades, "db.url");
    String usuario = propiedadObligatoria(propiedades, "db.user");
    String contrasena = propiedadObligatoria(propiedades, "db.password");

    try {
        return DriverManager.getConnection(url, usuario, contrasena);
    } catch (SQLException e) {
        throw new RuntimeException("No se pudo conectar con la base de datos", e);
    }
}
```

Importa `java.io.*`, `java.sql.*` y `java.util.Properties`. Añade
`config.properties` a `.gitignore`: un archivo config también expone la
contraseña si lo subes al repositorio. Puedes compartir un archivo de ejemplo
sin contraseña real; para producción, usa un gestor de secretos.

### JDBC: consulta segura con `PreparedStatement`

Usa `?` para los valores recibidos; no los pegues al SQL con `+`.

```java
String sql = "SELECT isbn, titulo FROM libros WHERE isbn = ?";

try (Connection connection = db.getConnection();
     PreparedStatement statement = connection.prepareStatement(sql)) {
    statement.setString(1, isbn);

    try (ResultSet resultado = statement.executeQuery()) {
        if (resultado.next()) {
            String titulo = resultado.getString("titulo");
            System.out.println(titulo);
        }
    }
} catch (SQLException e) {
    throw new RuntimeException("No se pudo buscar el libro", e);
}
```

El índice de los parámetros empieza en **1**. `executeQuery()` es para `SELECT`;
`executeUpdate()` es para `INSERT`, `UPDATE` y `DELETE`.

### JDBC: insertar y recuperar una clave generada

```java
String sql = "INSERT INTO autores (nombre) VALUES (?)";

try (Connection connection = db.getConnection();
     PreparedStatement statement = connection.prepareStatement(
             sql, Statement.RETURN_GENERATED_KEYS)) {
    statement.setString(1, autor.getNombre());
    statement.executeUpdate();

    try (ResultSet claves = statement.getGeneratedKeys()) {
        if (!claves.next()) {
            throw new SQLException("No se generó el ID del autor");
        }
        int idAutor = claves.getInt(1);
    }
} catch (SQLException e) {
    throw new RuntimeException("No se pudo insertar el autor", e);
}
```

### JDBC: `UPDATE` y `DELETE`

`executeUpdate()` devuelve el número de filas afectadas. Para un `DELETE`,
`> 0` indica que se borró una fila. En un `UPDATE`, un resultado `0` puede
significar que el registro no existe o que no cambió ningún valor, según el
controlador JDBC:

```java
String sql = "UPDATE libros SET disponible = ? WHERE isbn = ?";

try (Connection connection = db.getConnection();
     PreparedStatement statement = connection.prepareStatement(sql)) {
    statement.setBoolean(1, false);
    statement.setString(2, isbn);
    boolean actualizado = statement.executeUpdate() > 0;
} catch (SQLException e) {
    throw new RuntimeException("No se pudo actualizar el libro", e);
}
```

Para borrar, cambia el SQL por `DELETE FROM libros WHERE isbn = ?` y conserva
la comprobación `executeUpdate() > 0`.

### JDBC: transacción para varias operaciones

Si una operación compuesta falla, revierte todos sus cambios. Los recursos se
cierran con `try-with-resources`.

```java
try (Connection connection = db.getConnection()) {
    boolean autoCommitOriginal = connection.getAutoCommit();
    try {
        connection.setAutoCommit(false);

        // Ejecutar aquí todos los INSERT/UPDATE de la operación.

        connection.commit();
    } catch (SQLException e) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            e.addSuppressed(rollbackError);
        }
        throw e;
    } finally {
        connection.setAutoCommit(autoCommitOriginal);
    }
} catch (SQLException e) {
    throw new RuntimeException("La transacción no se pudo completar", e);
}
```

### SQL: consultas típicas

```sql
-- JOIN: libros con el nombre de su autor; conserva libros sin autor
SELECT l.isbn, l.titulo, a.nombre AS autor_nombre
FROM libros l
LEFT JOIN autores a ON a.id = l.autor_id;

-- Búsqueda parcial sin distinguir mayúsculas
SELECT *
FROM libros
WHERE LOWER(titulo) LIKE LOWER(?);
-- En Java: statement.setString(1, "%" + texto + "%");

-- Agregación: cantidad de libros por autor
SELECT a.nombre, COUNT(l.isbn) AS total
FROM autores a
LEFT JOIN libros l ON l.autor_id = a.id
GROUP BY a.id, a.nombre
ORDER BY total DESC;
```

### Jackson: leer JSON del classpath y convertir fechas

```java
ObjectMapper mapper = new ObjectMapper();
mapper.registerModule(new JavaTimeModule());

InputStream recurso = getClass().getResourceAsStream("/data/libros.json");
if (recurso == null) {
    throw new IllegalStateException("No se encontró /data/libros.json");
}

try (InputStream input = recurso) {
    List<Libros> libros = mapper.readValue(
            input,
            mapper.getTypeFactory().constructCollectionType(List.class, Libros.class));
} catch (IOException e) {
    throw new RuntimeException("No se pudo leer el JSON", e);
}
```

### Capas: dónde va cada responsabilidad

- `App`: crea y conecta los objetos principales; coordina el flujo.
- `Service`: aplica reglas de negocio y llama a repositorios.
- `Repository`: contiene SQL y convierte filas (`ResultSet`) en modelos.
- `Database`: obtiene conexiones JDBC.
- `model`: representa los datos; no contiene consultas SQL.

Ejemplo de composición en `App`:

```java
Lectura lectura = new Lectura();
List<Libros> libros = lectura.LecturaJson();

LibrosService service = new LibrosService(new LibrosRepository());
service.librosGuardar(libros);
```

**Recordatorio:** cierra `Connection`, `PreparedStatement` y `ResultSet` con
`try-with-resources`; captura `SQLException` para añadir contexto y conservar
la causa; valida entradas antes de ejecutar la operación.
