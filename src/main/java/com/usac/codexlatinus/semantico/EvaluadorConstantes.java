package com.usac.codexlatinus.semantico;

import com.usac.codexlatinus.ast.expresiones.Expresion;
import com.usac.codexlatinus.ast.expresiones.Literal;
import com.usac.codexlatinus.ast.expresiones.OperacionBinaria;
import com.usac.codexlatinus.ast.expresiones.OperacionUnaria;
import com.usac.codexlatinus.ast.expresiones.Operador;

/**
 * Calcula el valor entero de una expresion cuando se puede saber en tiempo de
 * compilacion.
 *
 * El enunciado dice: "El indice de un arreglo puede ser una expresion. Si la
 * expresion se puede evaluar al hacer la verificacion de semantica se debe
 * lanzar un error en caso de que se salga del rango declarado."
 *
 * O sea que hace falta distinguir dos situaciones:
 *   arreglo[2 + 3]  se evalua a 5      -> si 5 se sale del rango, es error
 *   arreglo[i]      depende de i       -> no se puede validar, se deja pasar
 *
 * Devolver null significa exactamente eso ultimo: no es constante.
 */
public final class EvaluadorConstantes {

    private EvaluadorConstantes() {
    }

    /**
     * @return el valor entero de la expresion, o null si depende de algo que
     *         solo se conoce en ejecucion (variables, llamadas, lecturas)
     */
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
