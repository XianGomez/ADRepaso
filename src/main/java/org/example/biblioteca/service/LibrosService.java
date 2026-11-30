package org.example.biblioteca.service;

import org.example.biblioteca.model.Libros;
import org.example.biblioteca.repository.LibrosRepository;

import java.util.List;
import java.util.Objects;

public class LibrosService {

    private final LibrosRepository librosRepository;

    public LibrosService(LibrosRepository librosRepository) {
        this.librosRepository = Objects.requireNonNull(librosRepository, "El repositorio es obligatorio");
    }



    /** Guarda los libros; el repositorio resuelve o crea los autores en la base de datos. */
    public void librosGuardar(List<Libros> libros) {
        if (libros == null) {
            throw new IllegalArgumentException("La lista de libros es obligatoria");
        }
        librosRepository.guardarLibros(libros);
    }

    public void librosPrintar(List<Libros> libros) {
        if (libros == null) {
            throw new IllegalArgumentException("La lista de libros es obligatoria");
        }
        libros.forEach(libro -> System.out.println(libro.getTitulo()));
    }
}
