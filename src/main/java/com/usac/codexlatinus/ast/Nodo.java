package com.usac.codexlatinus.ast;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Clase base de todos los nodos del AST. getEtiqueta()/getHijos() bastan para graficar
 * con una sola funcion recursiva; el recorrido con logica (semantico, traduccion) usa
 * el patron Visitor
 */
public abstract class Nodo {

    protected final int linea;
    protected final int columna;

    protected Nodo(int linea, int columna) {
        this.linea = linea;
        this.columna = columna;
    }

    public int getLinea()   { return linea; }
    public int getColumna() { return columna; }

    /** Texto que se muestra en la grafica del AST. */
    public abstract String getEtiqueta();

    /** Hijos en el orden en que deben dibujarse. Nunca devuelve null. */
    public abstract List<Nodo> getHijos();

    /** Recorrido con logica. */
    public abstract <T> T aceptar(Visitante<T> visitante);

    /** Arma la lista de hijos ignorando nulos y aplanando colecciones. */
    protected static List<Nodo> hijos(Object... elementos) {
        List<Nodo> lista = new ArrayList<>();
        for (Object elemento : elementos) {
            agregar(lista, elemento);
        }
        return lista;
    }

    private static void agregar(List<Nodo> lista, Object elemento) {
        if (elemento == null) {
            return;
        }
        if (elemento instanceof Collection<?> coleccion) {
            for (Object item : coleccion) {
                agregar(lista, item);
            }
        } else if (elemento instanceof Nodo nodo) {
            lista.add(nodo);
        }
    }

    @Override
    public String toString() {
        return getEtiqueta() + " (linea " + linea + ")";
    }
}
