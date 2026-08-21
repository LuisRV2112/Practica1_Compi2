package com.usac.codexlatinus.simbolos;

import com.usac.codexlatinus.ast.Tipo;

import java.util.List;

/** Funcion actio (tipo VACIO) o ratio (tipo de retorno concreto). */
public class SimboloFuncion extends Simbolo {

    private final List<SimboloVariable> parametros;

    public SimboloFuncion(String nombre, Tipo tipoRetorno, List<SimboloVariable> parametros,
                          int linea, int columna) {
        super(nombre, tipoRetorno, linea, columna);
        this.parametros = parametros == null ? List.of() : parametros;
    }

    public List<SimboloVariable> getParametros() { return parametros; }
    public Tipo getTipoRetorno()                 { return tipo; }
    public int getCantidadParametros()           { return parametros.size(); }

    /** True si es actio: no devuelve valor. */
    public boolean esActio() { return tipo.getBase() == Tipo.Base.VACIO; }

    @Override
    public Categoria getCategoria() { return Categoria.FUNCION; }

    @Override
    public String getDetalle() {
        if (parametros.isEmpty()) {
            return "sin parametros";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parametros.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(parametros.get(i).getNombre())
              .append(" : ").append(parametros.get(i).getTipo());
        }
        return sb.toString();
    }
}
