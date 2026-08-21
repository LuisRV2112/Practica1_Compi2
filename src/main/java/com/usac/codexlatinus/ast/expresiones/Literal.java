package com.usac.codexlatinus.ast.expresiones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.Visitante;

import java.util.List;

/** Valor constante escrito en el codigo: 10, 9.81, "texto", 'a', verum, falsus. */
public class Literal extends Expresion {

    private final Object valor;
    private final Tipo tipo;

    public Literal(Object valor, Tipo tipo, int linea, int columna) {
        super(linea, columna);
        this.valor = valor;
        this.tipo = tipo;
        setTipoCalculado(tipo);   // el tipo de un literal se conoce de una vez
    }

    public Object getValor() { return valor; }
    public Tipo getTipo()    { return tipo; }

    /** Texto original, tal como debe reimprimirse al traducir. */
    public String getTextoFuente() {
        return switch (tipo.getBase()) {
            case TEXTUM  -> "\"" + valor + "\"";
            case LITTERA -> "'" + valor + "'";
            case BOOL    -> Boolean.TRUE.equals(valor) ? "verum" : "falsus";
            default      -> String.valueOf(valor);
        };
    }

    @Override
    public String getEtiqueta() {
        return getTextoFuente() + "\\n(" + tipo + ")";
    }

    @Override
    public List<Nodo> getHijos() { return List.of(); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarLiteral(this); }
}
