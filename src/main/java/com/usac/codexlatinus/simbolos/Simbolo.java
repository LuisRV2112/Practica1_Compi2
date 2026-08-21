package com.usac.codexlatinus.simbolos;

import com.usac.codexlatinus.ast.Tipo;

/**
 * Base de todo lo que se registra en la tabla de simbolos.
 *
 * Guarda tambien el nombre y el nivel del ambito donde fue declarado, porque
 * el enunciado pide graficar la tabla y ahi hay que mostrar el alcance de cada
 * variable y funcion.
 */
public abstract class Simbolo {

    public enum Categoria {
        VARIABLE("Variable"),
        PARAMETRO("Parametro"),
        ARREGLO("Arreglo"),
        FUNCION("Funcion"),
        STRUCTURA("Structura");

        private final String descripcion;

        Categoria(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }

    protected final String nombre;
    protected final Tipo tipo;
    protected final int linea;
    protected final int columna;

    /** Se completan al declarar el simbolo en un ambito. */
    protected String nombreAmbito = "global";
    protected int nivelAmbito = 0;

    protected Simbolo(String nombre, Tipo tipo, int linea, int columna) {
        this.nombre = nombre;
        this.tipo = tipo;
        this.linea = linea;
        this.columna = columna;
    }

    public String getNombre()       { return nombre; }
    public Tipo getTipo()           { return tipo; }
    public int getLinea()           { return linea; }
    public int getColumna()         { return columna; }
    public String getNombreAmbito() { return nombreAmbito; }
    public int getNivelAmbito()     { return nivelAmbito; }

    void ubicarEn(String nombreAmbito, int nivelAmbito) {
        this.nombreAmbito = nombreAmbito;
        this.nivelAmbito = nivelAmbito;
    }

    public abstract Categoria getCategoria();

    /** Texto extra para la columna de detalle en la grafica de la tabla. */
    public abstract String getDetalle();

    @Override
    public String toString() {
        return getCategoria().getDescripcion() + " " + nombre + " : " + tipo;
    }
}
