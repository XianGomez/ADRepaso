package org.example.biblioteca.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.util.List;

/** Envoltorio XML: <libros><libro>...</libro></libros>. */
@JacksonXmlRootElement(localName = "libros")
public class ColeccionLibros {
    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "libro")
    private List<Libros> libros;

    public ColeccionLibros() {}

    public List<Libros> getLibros() {
        return libros;
    }
}
