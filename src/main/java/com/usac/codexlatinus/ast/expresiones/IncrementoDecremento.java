package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.instrucciones.Instruccion;

import java.util.List;

/**
 * x++ o x--.
 *
 * Implementa Instruccion ademas de extender Expresion porque el auxiliar
 * confirmo que sirve en cualquier parte, no solo como actualizacion del ciclo per.
 */
public class IncrementoDecremento extends Expresion implements Instruccion {

    private final Acceso destino;
    private final boolean incremento;

    public IncrementoDecremento(Acceso destino, boolean incremento, int linea, int columna) {
        super(linea, columna);
        this.destino = destino;
        this.incremento = incremento;
    }

    public Acceso getDestino()    { return destino; }
    public boolean esIncremento() { return incremento; }

    @Override
    public String getEtiqueta() { return incremento ? "++" : "--"; }

    @Override
    public List<Nodo> getHijos() { return hijos(destino); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarIncrementoDecremento(this); }
}
