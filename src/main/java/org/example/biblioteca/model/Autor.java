package org.example.biblioteca.model;


public class Autor {
    private String nombre;
    private String nacionalidad;
    private int anioNacimiento;

    public Autor() {}
    public Autor(String nombre, String nacionalidad, int anioNacimiento) {
        this.nombre = nombre;
        this.nacionalidad = nacionalidad;
        this.anioNacimiento = anioNacimiento;
    }

    public String getNombre() { return nombre; }
    public String getNacionalidad() { return nacionalidad; }
    public int getAnioNacimiento() { return anioNacimiento; }
}
