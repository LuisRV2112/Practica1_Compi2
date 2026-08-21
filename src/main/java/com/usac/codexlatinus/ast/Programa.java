package com.usac.codexlatinus.ast;

import com.usac.codexlatinus.ast.declaraciones.Funcion;
import com.usac.codexlatinus.ast.instrucciones.Instruccion;

import java.util.List;

/**
 * Raiz del AST. Refleja las tres secciones del lenguaje:
 *      VARIABILES>   declaraciones globales (opcional)
 *      MUNERA>       funciones (opcional)
 *      MAIOR>        cuerpo principal (obligatorio)
 */
public class Programa extends Nodo {

    private final List<Nodo> declaracionesGlobales;
    private final List<Funcion> funciones;
    private final List<Instruccion> principal;

    public Programa(List<Nodo> declaracionesGlobales, List<Funcion> funciones,
                    List<Instruccion> principal, int linea, int columna) {
        super(linea, columna);
        this.declaracionesGlobales = declaracionesGlobales == null ? List.of() : declaracionesGlobales;
        this.funciones = funciones == null ? List.of() : funciones;
        this.principal = principal == null ? List.of() : principal;
    }

    public List<Nodo> getDeclaracionesGlobales() { return declaracionesGlobales; }
    public List<Funcion> getFunciones()          { return funciones; }
    public List<Instruccion> getPrincipal()      { return principal; }

    @Override
    public String getEtiqueta() { return "PROGRAMA"; }

    @Override
    public List<Nodo> getHijos() { return hijos(declaracionesGlobales, funciones, principal); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarPrograma(this); }
}
