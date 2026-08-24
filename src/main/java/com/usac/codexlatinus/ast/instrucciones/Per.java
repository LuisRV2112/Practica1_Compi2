package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Expresion;

import java.util.List;

/**
 * per (inicializacion; condicion; actualizacion) { cuerpo }
 * Inicializacion y actualizacion se guardan como Nodo (declaracion/asignacion o ++/--).
 * El iterador vive en su propio ambito.
 */
public class Per extends Nodo implements Instruccion {

    private final Nodo inicializacion;
    private final Expresion condicion;
    private final Nodo actualizacion;
    private final List<Instruccion> cuerpo;

    public Per(Nodo inicializacion, Expresion condicion, Nodo actualizacion,
               List<Instruccion> cuerpo, int linea, int columna) {
        super(linea, columna);
        this.inicializacion = inicializacion;
        this.condicion = condicion;
        this.actualizacion = actualizacion;
        this.cuerpo = cuerpo == null ? List.of() : cuerpo;
    }

    public Nodo getInicializacion()      { return inicializacion; }
    public Expresion getCondicion()      { return condicion; }
    public Nodo getActualizacion()       { return actualizacion; }
    public List<Instruccion> getCuerpo() { return cuerpo; }

    @Override
    public String getEtiqueta() { return "per"; }

    @Override
    public List<Nodo> getHijos() { return hijos(inicializacion, condicion, actualizacion, cuerpo); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarPer(this); }
}
