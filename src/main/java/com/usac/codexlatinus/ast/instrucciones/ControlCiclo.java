package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/** perge (continue) e interrumpe (break); solo validos dentro de un ciclo. */
public class ControlCiclo extends Nodo implements Instruccion {

    private final boolean interrumpe;   // true = interrumpe, false = perge

    public ControlCiclo(boolean interrumpe, int linea, int columna) {
        super(linea, columna);
        this.interrumpe = interrumpe;
    }

    public boolean esInterrumpe() { return interrumpe; }

    @Override
    public String getEtiqueta() { return interrumpe ? "interrumpe" : "perge"; }

    @Override
    public List<Nodo> getHijos() { return List.of(); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarControlCiclo(this); }
}
