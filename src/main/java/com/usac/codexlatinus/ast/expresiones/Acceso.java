package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/**
 * Uso de una variable, con encadenamiento opcional de atributos e indices.
 * El auxiliar confirmo que la cadena puede tener cualquier profundidad:
 *      variable
 *      variable[i]
 *      variable.atributo
 *      variable.atributo[i].otroAtributo
 *
 * Tambien sirve de destino en una asignacion.
 */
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

    /**
     * Caso especial de la reserva de arreglo dentro de un literal de structura:
     *      animales: Animal[7]
     * Sintacticamente es identico a leer un arreglo, asi que el analisis
     * semantico usa esto para reconocerlo cuando el campo fue declarado
     * con 'series' y el nombre base coincide con una structura conocida.
     */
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
