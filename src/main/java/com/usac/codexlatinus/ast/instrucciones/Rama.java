package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Expresion;

import java.util.List;

/**
 * Una rama del si: la condicion mas su cuerpo.
 * La condicion es null en el 'aliter' final (el else sin condicion).
 */
public class Rama extends Nodo {

    private final Expresion condicion;
    private final List<Instruccion> cuerpo;

    public Rama(Expresion condicion, List<Instruccion> cuerpo, int linea, int columna) {
        super(linea, columna);
        this.condicion = condicion;
        this.cuerpo = cuerpo == null ? List.of() : cuerpo;
    }

    public Expresion getCondicion()      { return condicion; }
    public List<Instruccion> getCuerpo() { return cuerpo; }
    public boolean esRamaPorDefecto()    { return condicion == null; }

    @Override
    public String getEtiqueta() { return condicion == null ? "aliter" : "rama"; }

    @Override
    public List<Nodo> getHijos() { return hijos(condicion, cuerpo); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarRama(this); }
}
