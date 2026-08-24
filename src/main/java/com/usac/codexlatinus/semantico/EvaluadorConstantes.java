package com.usac.codexlatinus.semantico;

import com.usac.codexlatinus.ast.expresiones.Expresion;
import com.usac.codexlatinus.ast.expresiones.Literal;
import com.usac.codexlatinus.ast.expresiones.OperacionBinaria;
import com.usac.codexlatinus.ast.expresiones.OperacionUnaria;
import com.usac.codexlatinus.ast.expresiones.Operador;

public final class EvaluadorConstantes {

    private EvaluadorConstantes() {
    }

    /** Valor entero de la expresion, o null si no es constante. */
    public static Integer evaluar(Expresion expresion) {
        if (expresion == null) {
            return null;
        }

        if (expresion instanceof Literal literal) {
            return literal.getValor() instanceof Integer entero ? entero : null;
        }

        if (expresion instanceof OperacionUnaria unaria) {
            Integer valor = evaluar(unaria.getOperando());
            if (valor == null || unaria.getOperador() != Operador.NEGATIVO) {
                return null;
            }
            return -valor;
        }

        if (expresion instanceof OperacionBinaria binaria) {
            Integer izquierda = evaluar(binaria.getIzquierda());
            Integer derecha = evaluar(binaria.getDerecha());
            if (izquierda == null || derecha == null) {
                return null;
            }
            return aplicar(binaria.getOperador(), izquierda, derecha);
        }

        // Accesos a variables, llamadas a funciones y demas: no son constantes.
        return null;
    }

    private static Integer aplicar(Operador operador, int izquierda, int derecha) {
        return switch (operador) {
            case SUMA           -> izquierda + derecha;
            case RESTA          -> izquierda - derecha;
            case MULTIPLICACION -> izquierda * derecha;
            case DIVISION       -> derecha == 0 ? null : izquierda / derecha;
            default             -> null;   // relacionales y logicos no dan entero
        };
    }
}
