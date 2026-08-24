package com.usac.codexlatinus.simbolos;

import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.declaraciones.CampoStructura;

import java.util.LinkedHashMap;
import java.util.Map;

public class SimboloStructura extends Simbolo {

    private final Map<String, CampoStructura> campos = new LinkedHashMap<>();

    public SimboloStructura(String nombre, int linea, int columna) {
        super(nombre, Tipo.structura(nombre), linea, columna);
    }

    /** Agrega un atributo; false si el nombre ya existia. */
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
