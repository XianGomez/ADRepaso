package org.example.biblioteca.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@JacksonXmlRootElement(localName = "libro")
public class Libros {
    private String isbn;
    private String titulo;
    private Autor autor;
    @JacksonXmlElementWrapper(localName = "generos")
    @JacksonXmlProperty(localName = "genero")
    private List<String> generos;
    private int anioPublicacion;
    private int paginas;
    private BigDecimal precio;
    private boolean disponible;
    private LocalDate fechaAlta;
    private String edicion;






    public Libros() {}

    public Libros(String isbn, String titulo, Autor autor, List<String> generos, int anioPublicacion, int paginas, BigDecimal precio, boolean disponible, LocalDate fechaAlta, String edicion) {
        this.isbn = isbn;
        this.titulo = titulo;
        this.autor = autor;
        this.generos = generos;
        this.anioPublicacion = anioPublicacion;
        this.paginas = paginas;
        this.precio = precio;
        this.disponible = disponible;
        this.fechaAlta = fechaAlta;
        this.edicion = edicion;
    }

    public String getIsbn() { return isbn; }
    public String getTitulo() { return titulo; }
    public Autor getAutor() { return autor; }
    public List<String> getGeneros() { return generos; }
    public int getAnioPublicacion() { return anioPublicacion; }
    public int getPaginas() { return paginas; }
    public BigDecimal getPrecio() { return precio; }
    public boolean isDisponible() { return disponible; }
    public LocalDate getFechaAlta() { return fechaAlta; }
    public String getEdicion() {return edicion;}
}
