package com.usac.codexlatinus.ui;

import com.usac.codexlatinus.parser.CodexLatinusLexer;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Token;

import org.fife.ui.rsyntaxtextarea.AbstractTokenMaker;
import org.fife.ui.rsyntaxtextarea.TokenMap;

import javax.swing.text.Segment;
import java.util.ArrayList;
import java.util.List;

/**
 * Coloreado de sintaxis del editor.
 *
 * El ingeniero indico que el coloreado debe salir del analisis lexico propio y
 * no de un plugin, asi que esta clase NO usa las palabras predefinidas de
 * RSyntaxTextArea: corre nuestro CodexLatinusLexer sobre cada linea y traduce
 * cada token de ANTLR al color que le corresponde.
 *
 * Consecuencia practica: si se agrega una palabra reservada a la gramatica,
 * el editor la colorea automaticamente sin tocar esta clase.
 *
 * RSyntaxTextArea pide los tokens linea por linea y exige que la lista cubra la
 * linea COMPLETA sin huecos. Por eso:
 *   - los espacios y comentarios viajan por el canal oculto de ANTLR, para
 *     poder verlos aqui (el parser los sigue ignorando)
 *   - los caracteres que el lexer no reconoce se rellenan como token de error,
 *     que ademas es justo lo que se quiere resaltar en rojo
 *   - el comentario de bloque ## ... ## se maneja aparte, porque abarca varias
 *     lineas y RSyntaxTextArea solo da una a la vez
 */
public class ColoreadorCodex extends AbstractTokenMaker {

    /** Marca de "esta linea empezo dentro de un comentario de bloque". */
    private static final int DENTRO_DE_BLOQUE =
            org.fife.ui.rsyntaxtextarea.Token.COMMENT_MULTILINE;

    @Override
    public TokenMap getWordsToHighlight() {
        // Vacio a proposito: las palabras reservadas las decide el lexer.
        return new TokenMap();
    }

    @Override
    public org.fife.ui.rsyntaxtextarea.Token getTokenList(Segment texto,
                                                          int tipoInicial,
                                                          int desplazamiento) {
        resetTokenList();

        final int inicio = texto.offset;
        final int fin = texto.offset + texto.count;   // exclusivo
        int posicion = inicio;

        /* --- Caso 1: la linea viene dentro de un comentario de bloque --- */
        if (tipoInicial == DENTRO_DE_BLOQUE) {
            int cierre = buscar(texto, inicio, fin, "##");
            if (cierre < 0) {
                // Todo sigue siendo comentario y el bloque continua abajo.
                if (texto.count > 0) {
                    agregar(texto, inicio, fin - 1, DENTRO_DE_BLOQUE, desplazamiento);
                } else {
                    agregar(texto, inicio, inicio, DENTRO_DE_BLOQUE, desplazamiento);
                }
                return firstToken;   // sin addNullToken: el estado se propaga
            }
            int finComentario = cierre + 1;   // incluye los dos '#'
            agregar(texto, inicio, finComentario, DENTRO_DE_BLOQUE, desplazamiento);
            posicion = finComentario + 1;
        }

        /* --- Caso 2: recorrer el resto de la linea --- */
        while (posicion < fin) {
            int apertura = buscar(texto, posicion, fin, "##");

            if (apertura < 0) {
                colorearConLexer(texto, posicion, fin, desplazamiento);
                posicion = fin;
                break;
            }

            // Lo que hay antes del '##' se colorea normal.
            if (apertura > posicion) {
                colorearConLexer(texto, posicion, apertura, desplazamiento);
            }

            int cierre = buscar(texto, apertura + 2, fin, "##");
            if (cierre < 0) {
                // Bloque abierto que sigue en las lineas de abajo.
                agregar(texto, apertura, fin - 1, DENTRO_DE_BLOQUE, desplazamiento);
                return firstToken;   // sin addNullToken
            }
            int finComentario = cierre + 1;
            agregar(texto, apertura, finComentario, DENTRO_DE_BLOQUE, desplazamiento);
            posicion = finComentario + 1;
        }

        if (firstToken == null) {
            addNullToken();
        } else {
            addNullToken();
        }
        return firstToken;
    }

    /**
     * Corre el lexer de ANTLR sobre un tramo de la linea y emite un token de
     * color por cada token reconocido, rellenando los huecos con error.
     */
    private void colorearConLexer(Segment texto, int desde, int hasta, int desplazamiento) {
        String fragmento = new String(texto.array, desde, hasta - desde);

        List<Token> tokens = new ArrayList<>();
        try {
            CodexLatinusLexer lexer = new CodexLatinusLexer(CharStreams.fromString(fragmento));
            lexer.removeErrorListeners();   // los errores se pintan, no se reportan aqui

            Token token = lexer.nextToken();
            while (token.getType() != Token.EOF) {
                tokens.add(token);
                token = lexer.nextToken();
            }
        } catch (RuntimeException e) {
            // Si el lexer se atraganta, se pinta el tramo completo como error.
            agregar(texto, desde, hasta - 1,
                    org.fife.ui.rsyntaxtextarea.Token.ERROR_IDENTIFIER, desplazamiento);
            return;
        }

        int cursor = desde;
        for (Token token : tokens) {
            int inicioToken = desde + token.getStartIndex();
            int finToken = desde + token.getStopIndex();

            // Hueco: caracteres que el lexer no reconocio.
            if (inicioToken > cursor) {
                agregar(texto, cursor, inicioToken - 1,
                        org.fife.ui.rsyntaxtextarea.Token.ERROR_IDENTIFIER, desplazamiento);
            }
            agregar(texto, inicioToken, finToken, colorDe(token.getType()), desplazamiento);
            cursor = finToken + 1;
        }

        if (cursor < hasta) {
            agregar(texto, cursor, hasta - 1,
                    org.fife.ui.rsyntaxtextarea.Token.ERROR_IDENTIFIER, desplazamiento);
        }
    }

    /** Traduce un tipo de token de ANTLR al tipo de color de RSyntaxTextArea. */
    private int colorDe(int tipoAntlr) {
        return switch (tipoAntlr) {

            /* Marcadores de seccion: VARIABILES> MUNERA> MAIOR> VARIABILES[ */
            case CodexLatinusLexer.SEC_VARIABILES,
                 CodexLatinusLexer.SEC_MUNERA,
                 CodexLatinusLexer.SEC_MAIOR,
                 CodexLatinusLexer.VAR_BLOCK,
                 CodexLatinusLexer.FINIS_MAY
                    -> org.fife.ui.rsyntaxtextarea.Token.PREPROCESSOR;

            /* Palabras reservadas */
            case CodexLatinusLexer.ESTO,
                 CodexLatinusLexer.SERIES,
                 CodexLatinusLexer.STRUCTURA,
                 CodexLatinusLexer.FINIS,
                 CodexLatinusLexer.SI,
                 CodexLatinusLexer.ALITER,
                 CodexLatinusLexer.DUM,
                 CodexLatinusLexer.FACERE,
                 CodexLatinusLexer.PER,
                 CodexLatinusLexer.PERGE,
                 CodexLatinusLexer.INTERRUMPE,
                 CodexLatinusLexer.ACTIO,
                 CodexLatinusLexer.RATIO,
                 CodexLatinusLexer.REDDERE,
                 CodexLatinusLexer.NON
                    -> org.fife.ui.rsyntaxtextarea.Token.RESERVED_WORD;

            /* Tipos de dato */
            case CodexLatinusLexer.NUMERUS,
                 CodexLatinusLexer.DECIMALIS,
                 CodexLatinusLexer.TEXTUM,
                 CodexLatinusLexer.LITTERA,
                 CodexLatinusLexer.BOOL
                    -> org.fife.ui.rsyntaxtextarea.Token.DATA_TYPE;

            /* Literales booleanos: se resaltan distinto por ser palabra y valor */
            case CodexLatinusLexer.VERUM,
                 CodexLatinusLexer.FALSUS
                    -> org.fife.ui.rsyntaxtextarea.Token.LITERAL_BOOLEAN;

            /* Literales */
            case CodexLatinusLexer.ENTERO
                    -> org.fife.ui.rsyntaxtextarea.Token.LITERAL_NUMBER_DECIMAL_INT;
            case CodexLatinusLexer.DECIMAL
                    -> org.fife.ui.rsyntaxtextarea.Token.LITERAL_NUMBER_FLOAT;
            case CodexLatinusLexer.CADENA
                    -> org.fife.ui.rsyntaxtextarea.Token.LITERAL_STRING_DOUBLE_QUOTE;
            case CodexLatinusLexer.CARACTER
                    -> org.fife.ui.rsyntaxtextarea.Token.LITERAL_CHAR;

            /* Identificadores */
            case CodexLatinusLexer.ID
                    -> org.fife.ui.rsyntaxtextarea.Token.IDENTIFIER;

            /* Comentarios y espacios (viajan por el canal oculto) */
            case CodexLatinusLexer.COMENTARIO_LINEA
                    -> org.fife.ui.rsyntaxtextarea.Token.COMMENT_EOL;
            case CodexLatinusLexer.COMENTARIO_BLOQUE
                    -> org.fife.ui.rsyntaxtextarea.Token.COMMENT_MULTILINE;
            case CodexLatinusLexer.WS
                    -> org.fife.ui.rsyntaxtextarea.Token.WHITESPACE;

            /* Signos de agrupacion y puntuacion */
            case CodexLatinusLexer.PAR_A,
                 CodexLatinusLexer.PAR_C,
                 CodexLatinusLexer.LLAVE_A,
                 CodexLatinusLexer.LLAVE_C,
                 CodexLatinusLexer.COR_A,
                 CodexLatinusLexer.COR_C,
                 CodexLatinusLexer.PYC,
                 CodexLatinusLexer.COMA,
                 CodexLatinusLexer.DOSP,
                 CodexLatinusLexer.PUNTO
                    -> org.fife.ui.rsyntaxtextarea.Token.SEPARATOR;

            /* Todo lo demas son operadores */
            default -> org.fife.ui.rsyntaxtextarea.Token.OPERATOR;
        };
    }

    /**
     * Envoltura de addToken que calcula el desplazamiento en el documento.
     * RSyntaxTextArea trabaja con indices sobre el arreglo del Segment, pero
     * necesita saber a que posicion del documento corresponde cada token.
     */
    private void agregar(Segment texto, int inicio, int fin, int tipo, int desplazamiento) {
        if (fin < inicio) {
            return;
        }
        int posicionDocumento = desplazamiento + (inicio - texto.offset);
        addToken(texto, inicio, fin, tipo, posicionDocumento);
    }

    /** Busca una secuencia dentro del tramo indicado. Devuelve -1 si no aparece. */
    private int buscar(Segment texto, int desde, int hasta, String secuencia) {
        int largo = secuencia.length();
        for (int i = desde; i <= hasta - largo; i++) {
            boolean coincide = true;
            for (int j = 0; j < largo; j++) {
                if (texto.array[i + j] != secuencia.charAt(j)) {
                    coincide = false;
                    break;
                }
            }
            if (coincide) {
                return i;
            }
        }
        return -1;
    }
}
