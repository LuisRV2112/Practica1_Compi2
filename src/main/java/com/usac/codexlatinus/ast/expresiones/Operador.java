package com.usac.codexlatinus.ast.expresiones;

/**
 * Operadores del lenguaje. Cada uno conoce su simbolo y su categoria, que es
 * lo que decide las reglas de tipos en el analisis semantico:
 *
 *   ARITMETICO  el resultado toma la jerarquia mas alta de los operandos
 *   RELACIONAL  el resultado siempre es bool
 *   LOGICO      ambos operandos deben ser bool y el resultado es bool
 *
 * Los simbolos NO cambian al traducir a PigLatin (solo identificadores y
 * palabras reservadas), por eso se guarda el simbolo tal cual.
 */
public enum Operador {

    SUMA("+", Categoria.ARITMETICO),
    RESTA("-", Categoria.ARITMETICO),
    MULTIPLICACION("*", Categoria.ARITMETICO),
    DIVISION("/", Categoria.ARITMETICO),

    IGUAL_QUE("==", Categoria.RELACIONAL),
    DIFERENTE("!=", Categoria.RELACIONAL),
    MENOR("<", Categoria.RELACIONAL),
    MAYOR(">", Categoria.RELACIONAL),
    MENOR_IGUAL("<=", Categoria.RELACIONAL),
    MAYOR_IGUAL(">=", Categoria.RELACIONAL),

    AND("&&", Categoria.LOGICO),
    OR("||", Categoria.LOGICO),

    /* Unarios */
    NEGATIVO("-", Categoria.ARITMETICO),
    NON("non", Categoria.LOGICO);

    public enum Categoria { ARITMETICO, RELACIONAL, LOGICO }

    private final String simbolo;
    private final Categoria categoria;

    Operador(String simbolo, Categoria categoria) {
        this.simbolo = simbolo;
        this.categoria = categoria;
    }

    public String getSimbolo()      { return simbolo; }
    public Categoria getCategoria() { return categoria; }

    /** 'non' es palabra reservada, no simbolo: si se traduce a PigLatin. */
    public boolean esPalabraReservada() {
        return this == NON;
    }

    public static Operador desdeSimbolo(String simbolo) {
        for (Operador operador : values()) {
            if (operador.simbolo.equals(simbolo) && operador != NEGATIVO) {
                return operador;
            }
        }
        throw new IllegalArgumentException("Operador desconocido: " + simbolo);
    }
}
