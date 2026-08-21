package com.usac.codexlatinus.errores;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

/**
 * Captura los errores que ANTLR reporta durante el analisis lexico.
 * Se conecta al lexer con:
 *     lexer.removeErrorListeners();
 *     lexer.addErrorListener(new ErroresLexicos(listaErrores));
 *
 * Es importante remover los listeners por defecto, porque de lo contrario
 * ANTLR imprime los errores en consola en ingles y no quedan registrados.
 */
public class ErroresLexicos extends BaseErrorListener {

    private final ListaErrores errores;

    public ErroresLexicos(ListaErrores errores) {
        this.errores = errores;
    }

    @Override
    public void syntaxError(Recognizer<?, ?> recognizer,
                            Object offendingSymbol,
                            int linea,
                            int columna,
                            String mensaje,
                            RecognitionException e) {

        String lexema = extraerLexema(recognizer, mensaje);

        errores.agregar(
                TipoError.LEXICO,
                lexema,
                "Caracter no reconocido por el lenguaje: '" + lexema + "'",
                linea,
                columna + 1   // ANTLR cuenta columnas desde 0, la interfaz desde 1
        );
    }

    /**
     * En errores lexicos ANTLR no entrega un token (offendingSymbol viene en null),
     * asi que el lexema se recupera del texto que el lexer alcanzo a consumir.
     */
    private String extraerLexema(Recognizer<?, ?> recognizer, String mensaje) {
        if (recognizer instanceof Lexer lexer) {
            String texto = lexer.getErrorDisplay(
                    lexer.getInputStream().getText(
                            org.antlr.v4.runtime.misc.Interval.of(
                                    lexer._tokenStartCharIndex,
                                    lexer.getInputStream().index())));
            if (texto != null && !texto.isEmpty()) {
                return texto;
            }
        }
        // Respaldo: ANTLR manda mensajes del estilo  token recognition error at: 'x'
        int comilla = mensaje.indexOf('\'');
        if (comilla >= 0 && mensaje.lastIndexOf('\'') > comilla) {
            return mensaje.substring(comilla + 1, mensaje.lastIndexOf('\''));
        }
        return mensaje;
    }
}
