package com.usac.codexlatinus.ast;

import java.util.Objects;

/**
 * Sistema de tipos del lenguaje.
 *
 * La jerarquia de conversion implicita definida en el enunciado es:
 *      textum 5 > decimalis 4 > numerus 3 > littera 2 > bool 1
 * Al operar dos tipos compatibles el resultado toma SIEMPRE la jerarquia mas
 * alta. El textum es el unico incompatible con todas las operaciones salvo la
 * suma, donde se convierte en concatenacion.
 */
public class Tipo {

    public enum Base {
        NUMERUS, DECIMALIS, TEXTUM, LITTERA, BOOL,
        STRUCTURA,   // tipo definido por el usuario
        ARREGLO,     // series de algun tipo
        VACIO,       // retorno de una funcion actio
        ERROR        // se propaga cuando ya se reporto un error, evita cascadas
    }

    /* Instancias unicas para los tipos que no llevan informacion extra. */
    public static final Tipo NUMERUS   = new Tipo(Base.NUMERUS,   null, null);
    public static final Tipo DECIMALIS = new Tipo(Base.DECIMALIS, null, null);
    public static final Tipo TEXTUM    = new Tipo(Base.TEXTUM,    null, null);
    public static final Tipo LITTERA   = new Tipo(Base.LITTERA,   null, null);
    public static final Tipo BOOL      = new Tipo(Base.BOOL,      null, null);
    public static final Tipo VACIO     = new Tipo(Base.VACIO,     null, null);
    public static final Tipo ERROR     = new Tipo(Base.ERROR,     null, null);

    private final Base base;
    private final String nombreStructura;  // solo si base == STRUCTURA
    private final Tipo tipoElemento;       // solo si base == ARREGLO

    private Tipo(Base base, String nombreStructura, Tipo tipoElemento) {
        this.base = base;
        this.nombreStructura = nombreStructura;
        this.tipoElemento = tipoElemento;
    }

    public static Tipo structura(String nombre) {
        return new Tipo(Base.STRUCTURA, nombre, null);
    }

    public static Tipo arreglo(Tipo tipoElemento) {
        return new Tipo(Base.ARREGLO, null, tipoElemento);
    }

    /** Convierte una palabra reservada de tipo al Tipo correspondiente. */
    public static Tipo desdePalabra(String palabra) {
        return switch (palabra) {
            case "numerus"   -> NUMERUS;
            case "decimalis" -> DECIMALIS;
            case "textum"    -> TEXTUM;
            case "littera"   -> LITTERA;
            case "bool"      -> BOOL;
            default          -> structura(palabra);   // tipo de usuario
        };
    }

    public Base getBase()              { return base; }
    public String getNombreStructura() { return nombreStructura; }
    public Tipo getTipoElemento()      { return tipoElemento; }

    public boolean esArreglo()   { return base == Base.ARREGLO; }
    public boolean esStructura() { return base == Base.STRUCTURA; }
    public boolean esError()     { return base == Base.ERROR; }

    /** Los primitivos son los unicos que se pueden operar entre si. */
    public boolean esPrimitivo() {
        return switch (base) {
            case NUMERUS, DECIMALIS, TEXTUM, LITTERA, BOOL -> true;
            default -> false;
        };
    }

    /** Se puede usar en operaciones aritmeticas y relacionales (todo menos textum). */
    public boolean esNumerico() {
        return switch (base) {
            case NUMERUS, DECIMALIS, LITTERA, BOOL -> true;
            default -> false;
        };
    }

    /**
     * Jerarquia del enunciado. Un valor mayor gana al combinar dos tipos.
     * Los no primitivos devuelven 0: no participan en operaciones.
     */
    public int getJerarquia() {
        return switch (base) {
            case TEXTUM    -> 5;
            case DECIMALIS -> 4;
            case NUMERUS   -> 3;
            case LITTERA   -> 2;
            case BOOL      -> 1;
            default        -> 0;
        };
    }

    /** Devuelve el tipo de mayor jerarquia entre los dos. */
    public static Tipo dominante(Tipo a, Tipo b) {
        return a.getJerarquia() >= b.getJerarquia() ? a : b;
    }

    @Override
    public String toString() {
        return switch (base) {
            case STRUCTURA -> nombreStructura;
            case ARREGLO   -> "series de " + tipoElemento;
            case VACIO     -> "vacio";
            case ERROR     -> "error";
            default        -> base.name().toLowerCase();
        };
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tipo otro)) return false;
        return base == otro.base
                && Objects.equals(nombreStructura, otro.nombreStructura)
                && Objects.equals(tipoElemento, otro.tipoElemento);
    }

    @Override
    public int hashCode() {
        return Objects.hash(base, nombreStructura, tipoElemento);
    }
}
