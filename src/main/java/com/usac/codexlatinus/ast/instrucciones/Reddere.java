package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Expresion;

import java.util.List;

/** reddere expresion;  -- return. La expresion es null en una funcion actio. */
public class Reddere extends Nodo implements Instruccion {

    private final Expresion valor;

    public Reddere(Expresion valor, int linea, int columna) {
        super(linea, columna);
        this.valor = valor;
    }

    public Expresion getValor() { return valor; }
    public boolean tieneValor() { return valor != null; }

    @Override
    public String getEtiqueta() { return "reddere"; }

    @Override
    public List<Nodo> getHijos() { return hijos(valor); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarReddere(this); }
}
