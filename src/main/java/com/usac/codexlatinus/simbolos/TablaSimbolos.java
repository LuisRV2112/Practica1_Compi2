package com.usac.codexlatinus.simbolos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabla de simbolos con manejo de ambitos anidados.
 *
 * Detalle importante: al cerrar un ambito los simbolos NO se pierden. Se van
 * acumulando en un historial, porque el enunciado pide graficar la tabla
 * completa al terminar el analisis y para entonces todos los ambitos locales
 * ya estarian cerrados.
 *
 * Las structuras viven en un registro aparte del de variables. Un acceso como
 * mi_selva.animales[1].nombre obliga a saltar de definicion en definicion, y
 * mezclarlas con las variables volveria ese salto mucho mas enredado.
 */
public class TablaSimbolos {

    private final Ambito global = new Ambito("global", null);
    private Ambito actual = global;

    /** Registro de tipos definidos por el usuario, independiente del ambito. */
    private final Map<String, SimboloStructura> structuras = new LinkedHashMap<>();

    /** Todos los simbolos declarados, incluso los de ambitos ya cerrados. */
    private final List<Simbolo> historial = new ArrayList<>();

    public Ambito getAmbitoGlobal() { return global; }
    public Ambito getAmbitoActual() { return actual; }

    /* ------------------------- Ambitos ------------------------------- */

    /** Abre un ambito hijo. Devuelve el nuevo ambito actual. */
    public Ambito abrirAmbito(String nombre) {
        actual = new Ambito(nombre, actual);
        return actual;
    }

    /** Cierra el ambito actual y regresa al padre. */
    public void cerrarAmbito() {
        if (actual.getPadre() != null) {
            actual = actual.getPadre();
        }
    }

    /* ------------------------- Simbolos ------------------------------ */

    /**
     * Declara en el ambito actual.
     * @return false si ya existia un simbolo con ese nombre en este ambito
     */
    public boolean declarar(Simbolo simbolo) {
        if (!actual.declarar(simbolo)) {
            return false;
        }
        historial.add(simbolo);
        return true;
    }

    /** Busca subiendo por la cadena de ambitos. Null si no existe. */
    public Simbolo buscar(String nombre) {
        return actual.buscar(nombre);
    }

    /** Busca solo en el ambito actual, para detectar redeclaraciones. */
    public Simbolo buscarLocal(String nombre) {
        return actual.buscarLocal(nombre);
    }

    public SimboloVariable buscarVariable(String nombre) {
        return actual.buscar(nombre) instanceof SimboloVariable variable ? variable : null;
    }

    public SimboloFuncion buscarFuncion(String nombre) {
        return global.buscarLocal(nombre) instanceof SimboloFuncion funcion ? funcion : null;
    }

    /* ------------------------ Structuras ----------------------------- */

    /**
     * Registra una definicion de structura.
     * @return false si ya existia una con ese nombre
     */
    public boolean declararStructura(SimboloStructura structura) {
        if (structuras.containsKey(structura.getNombre())) {
            return false;
        }
        structura.ubicarEn(actual.getNombre(), actual.getNivel());
        structuras.put(structura.getNombre(), structura);
        historial.add(structura);
        return true;
    }

    public SimboloStructura buscarStructura(String nombre) {
        return structuras.get(nombre);
    }

    public boolean existeStructura(String nombre) {
        return structuras.containsKey(nombre);
    }

    public Map<String, SimboloStructura> getStructuras() {
        return structuras;
    }

    /* -------------------------- Reporte ------------------------------ */

    /** Todos los simbolos declarados durante el analisis, para la grafica. */
    public List<Simbolo> getHistorial() {
        return historial;
    }

    public void limpiar() {
        global.getSimbolos().clear();
        structuras.clear();
        historial.clear();
        actual = global;
    }
}
