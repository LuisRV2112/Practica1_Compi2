package com.usac.codexlatinus.ast.declaraciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.instrucciones.Instruccion;

import java.util.List;

/**
 * structura Nombre { campos } finis;
 *
 * Puede aparecer en VARIABILES> (global) o dentro del bloque VARIABILES[ ] de
 * una funcion (local). El enunciado exige validar que no se repitan los nombres
 * de los atributos.
 */
public class DeclaracionStructura extends Nodo implements Instruccion {

    private final String nombre;
    private final List<CampoStructura> campos;

    public DeclaracionStructura(String nombre, List<CampoStructura> campos, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.campos = campos == null ? List.of() : campos;
    }

    public String getNombre()                { return nombre; }
    public List<CampoStructura> getCampos()  { return campos; }

    public CampoStructura buscarCampo(String nombreCampo) {
        for (CampoStructura campo : campos) {
            if (campo.getNombre().equals(nombreCampo)) {
                return campo;
            }
        }
        return null;
    }

    @Override
    public String getEtiqueta() { return "structura " + nombre; }

    @Override
    public List<Nodo> getHijos() { return hijos(campos); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarDeclaracionStructura(this); }
}
