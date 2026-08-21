package com.usac.codexlatinus.ast.declaraciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Expresion;
import com.usac.codexlatinus.ast.instrucciones.Instruccion;

import java.util.List;

/**
 * esto nombre : tipo valor;
 *
 * El valor puede ser null (declaracion sin inicializar) o un literal de
 * structura cuando el tipo es definido por el usuario.
 */
public class DeclaracionVariable extends Nodo implements Instruccion {

    private final String nombre;
    private final Tipo tipo;
    private final Expresion valor;

    public DeclaracionVariable(String nombre, Tipo tipo, Expresion valor, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.tipo = tipo;
        this.valor = valor;
    }

    public String getNombre()   { return nombre; }
    public Tipo getTipo()       { return tipo; }
    public Expresion getValor() { return valor; }

    @Override
    public String getEtiqueta() { return "esto " + nombre + " : " + tipo; }

    @Override
    public List<Nodo> getHijos() { return hijos(valor); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarDeclaracionVariable(this); }
}
