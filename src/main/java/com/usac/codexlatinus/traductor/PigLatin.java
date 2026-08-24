package com.usac.codexlatinus.traductor;

public final class PigLatin {

    public static final String LEER     = "%OINK_OINK";
    public static final String IMPRIMIR = "%OINK";

    private static final String VOCALES = "aeiouAEIOU";

    private PigLatin() {
    }

    /** Busca la primera vocal y mueve al final todo lo anterior (el grupo de consonantes). */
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
