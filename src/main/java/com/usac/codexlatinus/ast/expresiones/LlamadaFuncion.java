package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.instrucciones.Instruccion;

import java.util.List;

/**
 * Llamada a una funcion.
 *
 * Es Expresion cuando se usa su valor (esto x : numerus calcular(10);)
 * y es Instruccion cuando se llama por su efecto (atacarCerdos(10, 0.5);).
 */
public class LlamadaFuncion extends Expresion implements Instruccion {

    private final String nombre;
    private final List<Expresion> argumentos;

    public LlamadaFuncion(String nombre, List<Expresion> argumentos, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.argumentos = argumentos == null ? List.of() : argumentos;
    }

    public String getNombre()               { return nombre; }
    public List<Expresion> getArgumentos()  { return argumentos; }

    @Override
    public String getEtiqueta() { return "llamada " + nombre + "( )"; }

    @Override
    public List<Nodo> getHijos() { return hijos(argumentos); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarLlamadaFuncion(this); }
}
