package org.example.biblioteca;

import org.example.biblioteca.model.Libros;
import org.example.biblioteca.service.Lectura;
import org.example.biblioteca.service.LibrosService;

import java.util.List;


public class App {
    public static void main(String[] args) {
        LibrosService librosService = new LibrosService();
        Lectura lectura = new Lectura();
        List<Libros> libros = lectura.LecturaJson();
        System.out.println(libros.size() + " libros leídos");
        librosService.librosGuardar(libros);


    }
}


