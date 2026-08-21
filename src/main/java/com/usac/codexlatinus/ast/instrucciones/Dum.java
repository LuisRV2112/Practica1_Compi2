package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Expresion;

import java.util.List;

/** dum (condicion) { cuerpo } finis;  -- while */
public class Dum extends Nodo implements Instruccion {

    private final Expresion condicion;
    private final List<Instruccion> cuerpo;

    public Dum(Expresion condicion, List<Instruccion> cuerpo, int linea, int columna) {
        super(linea, columna);
        this.condicion = condicion;
        this.cuerpo = cuerpo == null ? List.of() : cuerpo;
    }

    public Expresion getCondicion()      { return condicion; }
    public List<Instruccion> getCuerpo() { return cuerpo; }

    @Override
    public String getEtiqueta() { return "dum"; }

    @Override
    public List<Nodo> getHijos() { return hijos(condicion, cuerpo); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarDum(this); }
}
