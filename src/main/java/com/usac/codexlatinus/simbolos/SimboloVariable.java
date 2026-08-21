package com.usac.codexlatinus.simbolos;

import com.usac.codexlatinus.ast.Tipo;

/**
 * Variable, parametro o arreglo.
 *
 * En los arreglos se guarda la dimension YA EVALUADA cuando se pudo calcular en
 * tiempo de compilacion. El enunciado pide reportar error si un indice se sale
 * del rango declarado "si la expresion se puede evaluar", y sin este dato esa
 * validacion es imposible.
 */
public class SimboloVariable extends Simbolo {

    private final Categoria categoria;
    private final Integer dimension;      // null si no se pudo evaluar o no es arreglo
    private boolean inicializada;

    public SimboloVariable(String nombre, Tipo tipo, Categoria categoria,
                           Integer dimension, boolean inicializada,
                           int linea, int columna) {
        super(nombre, tipo, linea, columna);
        this.categoria = categoria;
        this.dimension = dimension;
        this.inicializada = inicializada;
    }

    /** Atajo para una variable simple. */
    public static SimboloVariable variable(String nombre, Tipo tipo, boolean inicializada,
                                           int linea, int columna) {
        return new SimboloVariable(nombre, tipo, Categoria.VARIABLE, null,
                inicializada, linea, columna);
    }

    public static SimboloVariable parametro(String nombre, Tipo tipo, int linea, int columna) {
        return new SimboloVariable(nombre, tipo, Categoria.PARAMETRO, null,
                true, linea, columna);
    }

    public static SimboloVariable arreglo(String nombre, Tipo tipoElemento, Integer dimension,
                                          boolean inicializado, int linea, int columna) {
        return new SimboloVariable(nombre, Tipo.arreglo(tipoElemento), Categoria.ARREGLO,
                dimension, inicializado, linea, columna);
    }

    public Integer getDimension()       { return dimension; }
    public boolean estaInicializada()   { return inicializada; }
    public void marcarInicializada()    { this.inicializada = true; }

    @Override
    public Categoria getCategoria() { return categoria; }

    @Override
    public String getDetalle() {
        if (categoria == Categoria.ARREGLO) {
            return dimension == null ? "dimension no evaluable" : "dimension " + dimension;
        }
        return inicializada ? "inicializada" : "sin inicializar";
    }
}
