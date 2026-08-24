package com.usac.codexlatinus.simbolos;

import java.util.LinkedHashMap;
import java.util.Map;

public class Ambito {

    private final String nombre;
    private final Ambito padre;
    private final int nivel;
    private final Map<String, Simbolo> simbolos = new LinkedHashMap<>();

    public Ambito(String nombre, Ambito padre) {
        this.nombre = nombre;
        this.padre = padre;
        this.nivel = padre == null ? 0 : padre.nivel + 1;
    }

    public String getNombre() { return nombre; }
    public Ambito getPadre()  { return padre; }
    public int getNivel()     { return nivel; }
    public Map<String, Simbolo> getSimbolos() { return simbolos; }

    /** Declara un simbolo en este ambito; false si el nombre ya estaba ocupado (redeclaracion). */
    public boolean declarar(Simbolo simbolo) {
        if (simbolos.containsKey(simbolo.getNombre())) {
            return false;
        }
        simbolo.ubicarEn(nombre, nivel);
        simbolos.put(simbolo.getNombre(), simbolo);
        return true;
    }

    /** Busca solo aqui, sin subir. Sirve para detectar redeclaraciones. */
    public Simbolo buscarLocal(String nombre) {
        return simbolos.get(nombre);
    }

    /** Busca aqui y, si no lo encuentra, sube por la cadena de ambitos. */
    public Simbolo buscar(String nombre) {
        Ambito actual = this;
        while (actual != null) {
            Simbolo encontrado = actual.simbolos.get(nombre);
            if (encontrado != null) {
                return encontrado;
            }
            actual = actual.padre;
        }
        return null;
    }

    @Override
    public String toString() {
        return nombre + " (nivel " + nivel + ", " + simbolos.size() + " simbolos)";
    }
}
