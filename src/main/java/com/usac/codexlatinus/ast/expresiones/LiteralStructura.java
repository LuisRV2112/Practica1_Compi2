package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/**
 * Literal de structura:  { nombre: "Yennifer", edad: 999 }
 *
 * nombreTipo puede venir null cuando el literal aparece en una asignacion
 * (mi_selva.animales[1] = { ... }); en ese caso el tipo se deduce del destino
 * durante el analisis semantico.
 *
 * El enunciado exige validar que TODOS los atributos tengan valor explicito y
 * del tipo correcto, y que el orden no importe.
 */
public class LiteralStructura extends Expresion {

    private final String nombreTipo;
    private final List<AsignacionCampo> campos;

    public LiteralStructura(String nombreTipo, List<AsignacionCampo> campos,
                            int linea, int columna) {
        super(linea, columna);
        this.nombreTipo = nombreTipo;
        this.campos = campos == null ? List.of() : campos;
    }

    public String getNombreTipo()             { return nombreTipo; }
    public List<AsignacionCampo> getCampos()  { return campos; }

    @Override
    public String getEtiqueta() {
        return nombreTipo == null ? "literal structura" : "literal " + nombreTipo;
    }

    @Override
    public List<Nodo> getHijos() { return hijos(campos); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarLiteralStructura(this); }
}
