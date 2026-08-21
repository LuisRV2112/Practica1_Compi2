package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/** Eslabon '[expresion]' de un acceso encadenado. */
public class SufijoIndice extends Sufijo {

    private final Expresion indice;

    public SufijoIndice(Expresion indice, int linea, int columna) {
        super(linea, columna);
        this.indice = indice;
    }

    public Expresion getIndice() { return indice; }

    @Override
    public String getEtiqueta() { return "[ ]"; }

    @Override
    public List<Nodo> getHijos() { return hijos(indice); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarSufijoIndice(this); }
}
