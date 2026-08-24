package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

public class Acceso extends Expresion {

    private final String nombreBase;
    private final List<Sufijo> sufijos;

    public Acceso(String nombreBase, List<Sufijo> sufijos, int linea, int columna) {
        super(linea, columna);
        this.nombreBase = nombreBase;
        this.sufijos = sufijos == null ? List.of() : sufijos;
    }

    public String getNombreBase()   { return nombreBase; }
    public List<Sufijo> getSufijos() { return sufijos; }

    /** True si es una variable pelada, sin '.' ni '[]'. */
    public boolean esSimple() { return sufijos.isEmpty(); }

    public boolean pareceReservaDeArreglo() {
        return sufijos.size() == 1 && sufijos.get(0) instanceof SufijoIndice;
    }

    @Override
    public String getEtiqueta() { return nombreBase; }

    @Override
    public List<Nodo> getHijos() { return hijos(sufijos); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarAcceso(this); }
}
