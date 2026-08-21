package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/** Operacion con dos operandos: aritmetica, relacional o logica. */
public class OperacionBinaria extends Expresion {

    private final Expresion izquierda;
    private final Operador operador;
    private final Expresion derecha;

    public OperacionBinaria(Expresion izquierda, Operador operador, Expresion derecha,
                            int linea, int columna) {
        super(linea, columna);
        this.izquierda = izquierda;
        this.operador = operador;
        this.derecha = derecha;
    }

    public Expresion getIzquierda() { return izquierda; }
    public Operador getOperador()   { return operador; }
    public Expresion getDerecha()   { return derecha; }

    @Override
    public String getEtiqueta() { return operador.getSimbolo(); }

    @Override
    public List<Nodo> getHijos() { return hijos(izquierda, derecha); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarOperacionBinaria(this); }
}
