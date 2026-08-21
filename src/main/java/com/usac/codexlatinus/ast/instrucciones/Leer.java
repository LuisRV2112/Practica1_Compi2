package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Acceso;

import java.util.List;

/**
 * destino <<   guarda lo leido en una variable
 * <<           solo consume la entrada
 *
 * Es la unica instruccion que NO lleva punto y coma (confirmado con el auxiliar).
 * Al traducir a PigLatin el '<<' se convierte en %OINK_OINK.
 */
public class Leer extends Nodo implements Instruccion {

    private final Acceso destino;   // null cuando es '<<' a secas

    public Leer(Acceso destino, int linea, int columna) {
        super(linea, columna);
        this.destino = destino;
    }

    public Acceso getDestino()   { return destino; }
    public boolean tieneDestino() { return destino != null; }

    @Override
    public String getEtiqueta() { return "<< leer"; }

    @Override
    public List<Nodo> getHijos() { return hijos(destino); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarLeer(this); }
}
