package org.example.biblioteca;

import org.example.biblioteca.model.Libros;
import org.example.biblioteca.repository.LibrosRepository;
import org.example.biblioteca.service.Lectura;
import org.example.biblioteca.service.LibrosService;

import java.util.List;

public class App {
    public static void main(String[] args) {
        Lectura lectura = new Lectura();
        List<Libros> libros = lectura.LecturaJson();

        System.out.println(libros.size() + " libros leídos");

        LibrosRepository librosRepository = new LibrosRepository();
        LibrosService librosService = new LibrosService(librosRepository);
        librosService.librosGuardar(libros);

        System.out.println("Libros guardados correctamente");
    }
}


