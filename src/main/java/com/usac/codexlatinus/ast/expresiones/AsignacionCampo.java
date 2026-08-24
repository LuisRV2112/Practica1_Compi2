package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;


public class AsignacionCampo extends Nodo {

    private final String nombre;
    private final Expresion valor;

    public AsignacionCampo(String nombre, Expresion valor, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.valor = valor;
    }

    public String getNombre()  { return nombre; }
    public Expresion getValor() { return valor; }

    @Override
    public String getEtiqueta() { return "campo " + nombre; }

    @Override
    public List<Nodo> getHijos() { return hijos(valor); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarAsignacionCampo(this); }
}
