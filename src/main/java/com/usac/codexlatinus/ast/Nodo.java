package com.usac.codexlatinus.ast;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Clase base de todos los nodos del AST.
 *
 * Cada nodo expone dos cosas de forma generica:
 *   - getEtiqueta(): el texto que se dibuja en la grafica del AST
 *   - getHijos():    los nodos que cuelgan de el
 *
 * Gracias a eso el generador de la grafica es una sola funcion recursiva y no
 * hace falta un metodo por cada tipo de nodo. El recorrido con logica (semantico,
 * traduccion a PigLatin) si usa el patron Visitante, que da chequeo en compilacion.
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

    /**
     * Arma la lista de hijos ignorando nulos y aplanando colecciones.
     * Permite que getHijos() sea casi siempre una sola linea.
     */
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
