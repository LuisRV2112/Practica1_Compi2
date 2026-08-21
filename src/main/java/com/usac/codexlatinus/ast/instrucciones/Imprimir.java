package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Expresion;

import java.util.List;

/**
 * >> valor >> valor;  -- se pueden encadenar cuantos se quiera.
 * Al traducir a PigLatin el '>>' se convierte en %OINK.
 */
public class Imprimir extends Nodo implements Instruccion {

    private final List<Expresion> valores;

    public Imprimir(List<Expresion> valores, int linea, int columna) {
        super(linea, columna);
        this.valores = valores == null ? List.of() : valores;
    }

    public List<Expresion> getValores() { return valores; }

    @Override
    public String getEtiqueta() { return ">> imprimir"; }

    @Override
    public List<Nodo> getHijos() { return hijos(valores); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarImprimir(this); }
}
