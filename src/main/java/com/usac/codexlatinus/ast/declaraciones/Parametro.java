package com.usac.codexlatinus.ast.declaraciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/** esto nombre : tipo   dentro de la lista de parametros de una funcion. */
public class Parametro extends Nodo {

    private final String nombre;
    private final Tipo tipo;

    public Parametro(String nombre, Tipo tipo, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.tipo = tipo;
    }

    public String getNombre() { return nombre; }
    public Tipo getTipo()     { return tipo; }

    @Override
    public String getEtiqueta() { return "param " + nombre + " : " + tipo; }

    @Override
    public List<Nodo> getHijos() { return List.of(); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarParametro(this); }
}
