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

## Fase 6 · Extras (opcional)

- Un menú por consola para llamar a las operaciones de la Fase 4.
- Tests con JUnit 5 usando una base de datos H2 **en memoria** (`jdbc:h2:mem:test`).
- Un `LibroRepository` que implemente una interfaz genérica `Repository<T, K>`.
- Paginación: `listar(int pagina, int tamanio)` con `LIMIT` / `OFFSET`.
- Importar un segundo JSON (créalo tú) con libros nuevos sin duplicar autores.

---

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
