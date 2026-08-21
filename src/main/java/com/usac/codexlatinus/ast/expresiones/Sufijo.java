package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;

/** Base de los eslabones de un acceso encadenado: .atributo o [indice]. */
public abstract class Sufijo extends Nodo {
    protected Sufijo(int linea, int columna) {
        super(linea, columna);
    }
}
