package com.usac.codexlatinus.traductor;

/**
 * Reglas de transformacion de una palabra a PigLatin.
 *
 * Ley de Consonantes: si empieza con una o mas consonantes, se mueven al final
 * y se agrega 'ay'.
 *      fuerza -> uerzafay        tabla -> ablatay
 *
 * Ley de Vocales: si empieza con vocal, solo se agrega 'way'.
 *      inicio -> inicioway       archivo -> archivoway
 *
 * Ley Porcina: las funciones especiales cambian de simbolo.
 *      <<  ->  %OINK_OINK        >>  ->  %OINK
 *
 * Solo se traducen identificadores y palabras reservadas. Los simbolos del
 * lenguaje, los numeros y el contenido de las cadenas quedan igual.
 */
public final class PigLatin {

    public static final String LEER     = "%OINK_OINK";
    public static final String IMPRIMIR = "%OINK";

    private static final String VOCALES = "aeiouAEIOU";

    private PigLatin() {
    }

    /**
     * Aplica la ley que corresponda segun con que empieza la palabra.
     *
     * Se busca la primera vocal: todo lo que este antes es el grupo de
     * consonantes que se mueve al final. Asi funciona igual con una consonante
     * (fuerza) que con varias (tres -> estray).
     */
    public static String traducir(String palabra) {
        if (palabra == null || palabra.isEmpty()) {
            return palabra;
        }

        int primeraVocal = 0;
        while (primeraVocal < palabra.length() && !esVocal(palabra.charAt(primeraVocal))) {
            primeraVocal++;
        }

        // Empieza con vocal: Ley de Vocales.
        if (primeraVocal == 0) {
            return palabra + "way";
        }

        // No tiene ninguna vocal: no hay nada que mover, solo se sufija.
        if (primeraVocal == palabra.length()) {
            return palabra + "ay";
        }

        // Ley de Consonantes.
        return palabra.substring(primeraVocal) + palabra.substring(0, primeraVocal) + "ay";
    }

    private static boolean esVocal(char caracter) {
        return VOCALES.indexOf(caracter) >= 0;
    }
}
