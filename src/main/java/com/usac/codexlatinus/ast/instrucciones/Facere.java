package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Expresion;

import java.util.List;

/** facere { cuerpo } dum (condicion);  -- do while, ejecuta al menos una vez */
public class Facere extends Nodo implements Instruccion {

    private final List<Instruccion> cuerpo;
    private final Expresion condicion;

    public Facere(List<Instruccion> cuerpo, Expresion condicion, int linea, int columna) {
        super(linea, columna);
        this.cuerpo = cuerpo == null ? List.of() : cuerpo;
        this.condicion = condicion;
    }

    public List<Instruccion> getCuerpo() { return cuerpo; }
    public Expresion getCondicion()      { return condicion; }

    @Override
    public String getEtiqueta() { return "facere ... dum"; }

    @Override
    public List<Nodo> getHijos() { return hijos(cuerpo, condicion); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarFacere(this); }
}
