package com.usac.codexlatinus.ui;

import com.usac.codexlatinus.errores.ErrorCompilacion;
import com.usac.codexlatinus.errores.ListaErrores;
import com.usac.codexlatinus.errores.TipoError;

import org.fife.ui.rsyntaxtextarea.RSyntaxDocument;
import org.fife.ui.rsyntaxtextarea.parser.AbstractParser;
import org.fife.ui.rsyntaxtextarea.parser.DefaultParseResult;
import org.fife.ui.rsyntaxtextarea.parser.DefaultParserNotice;
import org.fife.ui.rsyntaxtextarea.parser.ParseResult;
import org.fife.ui.rsyntaxtextarea.parser.ParserNotice;

import javax.swing.text.Element;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Marca los errores directamente sobre el codigo, con subrayado ondulado y un
 * tooltip que explica el problema al pasar el mouse por encima.
 *
 * Es mucho mas util que la tabla sola: en la tabla hay que leer un numero de
 * linea y buscarla; aca el error se ve donde esta.
 *
 * No vuelve a analizar nada. Recibe la lista de errores que ya produjo el
 * compilador y solo la traduce a marcas que RSyntaxTextArea sabe dibujar.
 */
public class ParserErrores extends AbstractParser {

    private static final Color COLOR_LEXICO     = new Color(0xF44747);
    private static final Color COLOR_SINTACTICO = new Color(0xFF8C42);
    private static final Color COLOR_SEMANTICO  = new Color(0xDCDCAA);

    private List<ErrorCompilacion> errores = new ArrayList<>();

    /** Actualiza las marcas. Llamar antes de forceReparsing() en el editor. */
    public void setErrores(ListaErrores lista) {
        this.errores = lista == null ? new ArrayList<>() : new ArrayList<>(lista.getErrores());
    }

    public void limpiar() {
        this.errores = new ArrayList<>();
    }

    @Override
    public ParseResult parse(RSyntaxDocument documento, String estilo) {
        DefaultParseResult resultado = new DefaultParseResult(this);

        Element raiz = documento.getDefaultRootElement();
        int totalLineas = raiz.getElementCount();

        for (ErrorCompilacion error : errores) {
            int linea = error.getLinea() - 1;   // RSyntaxTextArea cuenta desde 0
            if (linea < 0 || linea >= totalLineas) {
                continue;
            }

            Element elemento = raiz.getElement(linea);
            int inicioLinea = elemento.getStartOffset();
            int finLinea = elemento.getEndOffset() - 1;   // sin el salto de linea

            // La columna viene contada desde 1.
            int inicio = inicioLinea + Math.max(0, error.getColumna() - 1);
            inicio = Math.min(inicio, finLinea);

            // Se subraya el lexema; si no se conoce, hasta el fin de la linea.
            int largo = error.getLexema().isEmpty() ? finLinea - inicio : error.getLexema().length();
            largo = Math.max(1, Math.min(largo, finLinea - inicio));

            DefaultParserNotice aviso = new DefaultParserNotice(
                    this, textoDelTooltip(error), linea, inicio, largo);

            aviso.setLevel(error.getTipo() == TipoError.SEMANTICO
                    ? ParserNotice.Level.WARNING
                    : ParserNotice.Level.ERROR);
            aviso.setColor(colorDe(error.getTipo()));

            resultado.addNotice(aviso);
        }
        return resultado;
    }

    /** El tooltip incluye el tipo para saber de que fase viene el error. */
    private String textoDelTooltip(ErrorCompilacion error) {
        return "[" + error.getTipo().getDescripcion() + "] " + error.getDescripcion();
    }

    private Color colorDe(TipoError tipo) {
        return switch (tipo) {
            case LEXICO     -> COLOR_LEXICO;
            case SINTACTICO -> COLOR_SINTACTICO;
            case SEMANTICO  -> COLOR_SEMANTICO;
        };
    }
}
