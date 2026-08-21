package com.usac.codexlatinus.ast.declaraciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Expresion;
import com.usac.codexlatinus.ast.instrucciones.Instruccion;

import java.util.List;

/**
 * series nombre[dimension] : tipo {valores};
 *
 * La lista de valores es vacia cuando el arreglo se declara sin inicializar.
 * El enunciado pide validar que la cantidad de valores calce con la dimension
 * y que los indices no se salgan del rango cuando se puedan evaluar.
 */
public class DeclaracionArreglo extends Nodo implements Instruccion {

    private final String nombre;
    private final Expresion dimension;
    private final Tipo tipoElemento;
    private final List<Expresion> valores;

    public DeclaracionArreglo(String nombre, Expresion dimension, Tipo tipoElemento,
                              List<Expresion> valores, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.dimension = dimension;
        this.tipoElemento = tipoElemento;
        this.valores = valores == null ? List.of() : valores;
    }

    public String getNombre()           { return nombre; }
    public Expresion getDimension()     { return dimension; }
    public Tipo getTipoElemento()       { return tipoElemento; }
    public List<Expresion> getValores() { return valores; }
    public boolean tieneValores()       { return !valores.isEmpty(); }

    @Override
    public String getEtiqueta() { return "series " + nombre + " : " + tipoElemento; }

    @Override
    public List<Nodo> getHijos() { return hijos(dimension, valores); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarDeclaracionArreglo(this); }
}
