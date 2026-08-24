package com.usac.codexlatinus.pila;

import java.util.ArrayList;
import java.util.List;

/** Foto de la pila despues de una operacion del analizador, para poder avanzar/retroceder paso a paso. */
public class EstadoPila {

    public enum Operacion {
        SHIFT("shift"),          // se consumio un token de la entrada
        REDUCE("reduce"),        // una regla se completo y reemplazo a sus simbolos
        ACEPTAR("accept"),       // se termino de reconocer el programa
        ERROR("error");

        private final String descripcion;

        Operacion(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }

    private final int numero;
    private final Operacion operacion;
    private final String detalle;
    private final List<String> pila;   // indice 0 = fondo de la pila
    private final int linea;

    public EstadoPila(int numero, Operacion operacion, String detalle,
                      List<String> pila, int linea) {
        this.numero = numero;
        this.operacion = operacion;
        this.detalle = detalle;
        this.pila = new ArrayList<>(pila);   // copia: la pila original sigue cambiando
        this.linea = linea;
    }

    public int getNumero()          { return numero; }
    public Operacion getOperacion() { return operacion; }
    public String getDetalle()      { return detalle; }
    public List<String> getPila()   { return pila; }
    public int getLinea()           { return linea; }

    /** Linea que se muestra en el log. */
    public String getTextoLog() {
        return operacion.getDescripcion() + " " + detalle;
    }

    @Override
    public String toString() {
        return "[" + numero + "] " + getTextoLog();
    }
}
