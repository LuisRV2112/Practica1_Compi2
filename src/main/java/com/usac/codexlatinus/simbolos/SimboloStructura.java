package com.usac.codexlatinus.simbolos;

import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.declaraciones.CampoStructura;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Definicion de una structura.
 *
 * Se registra aparte de las variables porque resolver un acceso encadenado como
 * mi_selva.animales[1].nombre obliga a ir saltando de definicion en definicion,
 * y tener un registro dedicado de tipos hace ese salto directo.
 *
 * Se usa LinkedHashMap para conservar el orden de declaracion de los atributos,
 * que es el que se muestra en la grafica de la tabla.
 */
public class SimboloStructura extends Simbolo {

    private final Map<String, CampoStructura> campos = new LinkedHashMap<>();

    public SimboloStructura(String nombre, int linea, int columna) {
        super(nombre, Tipo.structura(nombre), linea, columna);
    }

    /**
     * Agrega un atributo.
     * @return false si el nombre ya existia (el enunciado pide validarlo)
     */
    public boolean agregarCampo(CampoStructura campo) {
        if (campos.containsKey(campo.getNombre())) {
            return false;
        }
        campos.put(campo.getNombre(), campo);
        return true;
    }

    public CampoStructura getCampo(String nombre) { return campos.get(nombre); }
    public boolean tieneCampo(String nombre)      { return campos.containsKey(nombre); }
    public Map<String, CampoStructura> getCampos() { return campos; }

    @Override
    public Categoria getCategoria() { return Categoria.STRUCTURA; }

    @Override
    public String getDetalle() {
        return campos.size() + " atributo(s): " + String.join(", ", campos.keySet());
    }
}
