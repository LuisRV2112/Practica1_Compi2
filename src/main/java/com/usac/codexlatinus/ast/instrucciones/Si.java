package com.usac.codexlatinus.ast.instrucciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/**
 * si (...) { } aliter (...) { } aliter { } finis;
 *
 * Todas las ramas van en una sola lista. La ultima puede ser la rama por
 * defecto (sin condicion). Tenerlas asi hace trivial la validacion de
 * "la funcion retorna en todos los caminos": basta con que retornen todas y
 * que exista la rama por defecto.
 */
public class Si extends Nodo implements Instruccion {

    private final List<Rama> ramas;

    public Si(List<Rama> ramas, int linea, int columna) {
        super(linea, columna);
        this.ramas = ramas == null ? List.of() : ramas;
    }

    public List<Rama> getRamas() { return ramas; }

    public boolean tieneRamaPorDefecto() {
        return !ramas.isEmpty() && ramas.get(ramas.size() - 1).esRamaPorDefecto();
    }

    @Override
    public String getEtiqueta() { return "si"; }

    @Override
    public List<Nodo> getHijos() { return hijos(ramas); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarSi(this); }
}
