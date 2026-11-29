package org.example.biblioteca.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import org.example.biblioteca.model.Autor;
import org.example.biblioteca.model.ColeccionLibros;
import org.example.biblioteca.model.Libros;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class Lectura {

    public List<Libros> LecturaJson() {
        ObjectMapper objMapper = new ObjectMapper();
        //Para convertir el LocalDate
        objMapper.registerModule(new JavaTimeModule());

        InputStream recurso = getClass().getResourceAsStream("/data/libros.json");
        if (recurso == null) {
            throw new IllegalStateException("No se encontró /data/libros.json en el classpath");
        }
        try (InputStream in = recurso) {
            return objMapper.readValue(in, objMapper.getTypeFactory()
                    .constructCollectionType(List.class, Libros.class));
        } catch (Exception e) {
            throw new RuntimeException("No se pudo leer /data/libros.json", e);
        }
    }

    public List<Libros> LecturaCsv() {
        InputStream recurso = getClass().getResourceAsStream("/data/libros.csv");
        if (recurso == null) throw new IllegalStateException("No se encontró /data/libros.csv en el classpath");

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(recurso, StandardCharsets.UTF_8))) {
            List<Libros> libros = new ArrayList<>();
            reader.readLine();

            String linea;
            while ((linea = reader.readLine()) != null) {
                if (linea.trim().isEmpty()) continue;

                String[] c = linea.split(",", -1);
                if (c.length < 12) throw new IllegalArgumentException("La fila CSV debe tener 12 columnas");

                Autor autor = c[2].trim().isEmpty() ? null : new Autor(
                        c[2].trim(), c[3].trim(),
                        c[4].trim().isEmpty() ? 0 : Integer.parseInt(c[4].trim()));
                List<String> generos = c[5].trim().isEmpty()
                        ? Collections.emptyList()
                        : Arrays.asList(c[5].trim().split("\\|"));

                libros.add(new Libros(
                        c[0].trim(), c[1].trim(), autor, generos,
                        Integer.parseInt(c[6].trim()), Integer.parseInt(c[7].trim()),
                        c[8].trim().isEmpty() ? null : new BigDecimal(c[8].trim()),
                        Boolean.parseBoolean(c[9].trim()),
                        c[10].trim().isEmpty() ? null : LocalDate.parse(c[10].trim()),
                        c[11].trim()));
            }
            return libros;
        } catch (Exception e) {
            throw new RuntimeException("No se pudo leer /data/libros.csv", e);
        }
    }

    public List<Libros> LecturaXml() {
        XmlMapper mapper = new XmlMapper();
        mapper.registerModule(new JavaTimeModule());
        InputStream recurso = getClass().getResourceAsStream("/data/libros.xml");
        if (recurso == null) throw new IllegalStateException("No se encontró /data/libros.xml en el classpath");
        try (InputStream in = recurso) {
            return mapper.readValue(in, ColeccionLibros.class).getLibros();
        } catch (Exception e) {
            throw new RuntimeException("No se pudo leer /data/libros.xml", e);
        }
    }

}
