package com.usac.codexlatinus.ast.declaraciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/**
 * Atributo declarado dentro de una structura:
 *      esto nombre : textum;
 *      series animales : Animal;     (arreglo, sin dimension)
 *
 * El auxiliar confirmo que aqui NO se declara la dimension del arreglo ni se
 * ponen valores por defecto: ambas cosas van al crear la variable.
 */
public class CampoStructura extends Nodo {

    private final String nombre;
    private final Tipo tipo;
    private final boolean esArreglo;

    public CampoStructura(String nombre, Tipo tipo, boolean esArreglo, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.tipo = tipo;
        this.esArreglo = esArreglo;
    }

    public String getNombre()  { return nombre; }
    public boolean esArreglo() { return esArreglo; }

    /** Tipo del elemento. Para el tipo completo del campo usar getTipoCompleto(). */
    public Tipo getTipo() { return tipo; }

    public Tipo getTipoCompleto() { return esArreglo ? Tipo.arreglo(tipo) : tipo; }

    @Override
    public String getEtiqueta() {
        return (esArreglo ? "series " : "esto ") + nombre + " : " + tipo;
    }

    @Override
    public List<Nodo> getHijos() { return List.of(); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarCampoStructura(this); }
}
