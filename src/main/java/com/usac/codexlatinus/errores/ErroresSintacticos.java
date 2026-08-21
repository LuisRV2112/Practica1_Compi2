package com.usac.codexlatinus.errores;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.Vocabulary;
import org.antlr.v4.runtime.misc.IntervalSet;

/**
 * Captura los errores del analisis sintactico y los traduce a mensajes
 * legibles en espanol, incluyendo que tokens se esperaban en esa posicion.
 *
 * Se conecta al parser con:
 *     parser.removeErrorListeners();
 *     parser.addErrorListener(new ErroresSintacticos(listaErrores));
 */
public class ErroresSintacticos extends BaseErrorListener {

    /** Cuantos tokens esperados como maximo se listan en el mensaje. */
    private static final int MAX_ESPERADOS = 6;

    private final ListaErrores errores;

    public ErroresSintacticos(ListaErrores errores) {
        this.errores = errores;
    }

    @Override
    public void syntaxError(Recognizer<?, ?> recognizer,
                            Object offendingSymbol,
                            int linea,
                            int columna,
                            String mensaje,
                            RecognitionException e) {

        String lexema = "";
        if (offendingSymbol instanceof Token token) {
            lexema = token.getType() == Token.EOF ? "<fin de archivo>" : token.getText();
        }

        StringBuilder descripcion = new StringBuilder();
        descripcion.append("No se esperaba '").append(lexema).append("'");

        String esperados = tokensEsperados(recognizer, e);
        if (!esperados.isEmpty()) {
            descripcion.append(". Se esperaba: ").append(esperados);
        }

        String regla = reglaActual(recognizer);
        if (regla != null) {
            descripcion.append(" (dentro de: ").append(regla).append(")");
        }

        errores.agregar(
                TipoError.SINTACTICO,
                lexema,
                descripcion.toString(),
                linea,
                columna + 1
        );
    }

    /** Construye la lista legible de tokens validos en la posicion del error. */
    private String tokensEsperados(Recognizer<?, ?> recognizer, RecognitionException e) {
        if (!(recognizer instanceof Parser parser)) {
            return "";
        }

        IntervalSet esperados = (e != null && e.getExpectedTokens() != null)
                ? e.getExpectedTokens()
                : parser.getExpectedTokens();

        if (esperados == null || esperados.size() == 0) {
            return "";
        }

        Vocabulary vocabulario = parser.getVocabulary();

        StringBuilder sb = new StringBuilder();
        int contador = 0;

        for (int tipo : esperados.toList()) {
            if (contador >= MAX_ESPERADOS) {
                sb.append(", ...");
                break;
            }
            // getDisplayName devuelve el nombre literal si existe ("';'"),
            // y si no el simbolico ("ID"). Existe en toda la API de ANTLR4.
            String nombre = vocabulario.getDisplayName(tipo);
            if (nombre == null || nombre.isBlank()) {
                continue;
            }
            if (contador > 0) {
                sb.append(", ");
            }
            sb.append(nombre);
            contador++;
        }
        return sb.toString();
    }

    /** Nombre de la regla gramatical donde ocurrio el error. Ayuda mucho a depurar. */
    private String reglaActual(Recognizer<?, ?> recognizer) {
        if (recognizer instanceof Parser parser && parser.getContext() != null) {
            int indice = parser.getContext().getRuleIndex();
            String[] reglas = parser.getRuleNames();
            if (indice >= 0 && indice < reglas.length) {
                return reglas[indice];
            }
        }
        return null;
    }
}
