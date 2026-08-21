package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Tipo;

/**
 * Base de todo lo que produce un valor.
 *
 * El campo tipoCalculado lo llena el analisis semantico al recorrer el arbol;
 * queda guardado en el nodo para que la grafica del AST y el traductor a
 * PigLatin puedan consultarlo sin volver a calcularlo.
 */
public abstract class Expresion extends Nodo {

    private Tipo tipoCalculado;

    protected Expresion(int linea, int columna) {
        super(linea, columna);
    }

    public Tipo getTipoCalculado()          { return tipoCalculado; }
    public void setTipoCalculado(Tipo tipo) { this.tipoCalculado = tipo; }
}
