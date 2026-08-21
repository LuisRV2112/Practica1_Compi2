package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.expresiones.Acceso;
import com.usac.codexlatinus.ast.expresiones.Expresion;

import java.util.List;

/** destino = valor;  El destino puede ser encadenado: mi_selva.animales[1] = ... */
public class Asignacion extends Nodo implements Instruccion {

    private final Acceso destino;
    private final Expresion valor;

    public Asignacion(Acceso destino, Expresion valor, int linea, int columna) {
        super(linea, columna);
        this.destino = destino;
        this.valor = valor;
    }

    public Acceso getDestino()  { return destino; }
    public Expresion getValor() { return valor; }

    @Override
    public String getEtiqueta() { return "="; }

    @Override
    public List<Nodo> getHijos() { return hijos(destino, valor); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarAsignacion(this); }
}
