package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/**
 * Reserva de espacio para un arreglo dentro de un literal de structura:
 *      animales: Animal[7]
 *      conteos:  numerus[3]
 *
 * El auxiliar confirmo que la dimension se da al declarar la VARIABLE, no al
 * definir la structura, y que NO se acepta inicializarlo aqui.
 */
public class ReservaArreglo extends Expresion {

    private final Tipo tipoElemento;
    private final Expresion dimension;

    public ReservaArreglo(Tipo tipoElemento, Expresion dimension, int linea, int columna) {
        super(linea, columna);
        this.tipoElemento = tipoElemento;
        this.dimension = dimension;
        setTipoCalculado(Tipo.arreglo(tipoElemento));
    }

    public Tipo getTipoElemento()  { return tipoElemento; }
    public Expresion getDimension() { return dimension; }

    @Override
    public String getEtiqueta() { return "reserva " + tipoElemento + "[ ]"; }

    @Override
    public List<Nodo> getHijos() { return hijos(dimension); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarReservaArreglo(this); }
}
