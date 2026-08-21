package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/** Eslabon '.nombre' de un acceso encadenado. */
public class SufijoAtributo extends Sufijo {

    private final String nombre;

    public SufijoAtributo(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    public String getNombre() { return nombre; }

    @Override
    public String getEtiqueta() { return "." + nombre; }

    @Override
    public List<Nodo> getHijos() { return List.of(); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarSufijoAtributo(this); }
}
