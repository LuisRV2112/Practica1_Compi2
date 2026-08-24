package com.usac.codexlatinus.errores;

import com.usac.codexlatinus.parser.CodexLatinusBaseListener;
import com.usac.codexlatinus.parser.CodexLatinusParser;

import org.antlr.v4.runtime.Token;

/**
 * El lenguaje es tipado: el booleano debe declararse con 'bool' (esto x : bool verum;).
 * La gramatica sigue reconociendo la forma sin tipo a proposito, para reportar un
 * error semantico claro en vez de una cascada de errores sintacticos.
 * PERMITIR_SIN_TIPO en true permite ambas formas sin tocar la gramatica.
 */
public class ValidadorFormaBooleana extends CodexLatinusBaseListener {

    /** Interruptor unico por si se vuelve a permitir la sintaxis especial. */
    public static final boolean PERMITIR_SIN_TIPO = false;

    private final ListaErrores errores;

    public ValidadorFormaBooleana(ListaErrores errores) {
        this.errores = errores;
    }

    /*  esto mi_booleano : verum;  */
    @Override
    public void enterVarBoolSinTipo(CodexLatinusParser.VarBoolSinTipoContext ctx) {
        if (PERMITIR_SIN_TIPO) {
            return;
        }
        Token literal = tokenLiteral(ctx.VERUM(), ctx.FALSUS());
        reportar(ctx.ID().getText(), literal,
                "Falta el tipo en la declaracion de '" + ctx.ID().getText()
                        + "'. El booleano debe escribirse: esto " + ctx.ID().getText()
                        + " : bool " + literal.getText() + ";");
    }

    /*  esto activo : verum;   dentro de una structura  */
    @Override
    public void enterCampoBoolSinTipo(CodexLatinusParser.CampoBoolSinTipoContext ctx) {
        if (PERMITIR_SIN_TIPO) {
            return;
        }
        Token literal = tokenLiteral(ctx.VERUM(), ctx.FALSUS());
        reportar(ctx.ID().getText(), literal,
                "Falta el tipo en el atributo '" + ctx.ID().getText()
                        + "'. Debe escribirse: esto " + ctx.ID().getText() + " : bool;"
                        + " (los atributos de una structura no llevan valor por defecto)");
    }

    /*  series valores[2] : {verum, falsus};  */
    @Override
    public void enterArregloSinTipo(CodexLatinusParser.ArregloSinTipoContext ctx) {
        if (PERMITIR_SIN_TIPO) {
            return;
        }
        Token dosPuntos = ctx.DOSP().getSymbol();
        reportar(ctx.ID().getText(), dosPuntos,
                "Falta el tipo en el arreglo '" + ctx.ID().getText()
                        + "'. Debe escribirse: series " + ctx.ID().getText()
                        + "[...] : bool { ... };");
    }

    /* ------------------------------------------------------------------ */

    private Token tokenLiteral(org.antlr.v4.runtime.tree.TerminalNode verum,
                               org.antlr.v4.runtime.tree.TerminalNode falsus) {
        return verum != null ? verum.getSymbol() : falsus.getSymbol();
    }

    private void reportar(String lexema, Token posicion, String descripcion) {
        errores.semantico(lexema, descripcion,
                posicion.getLine(), posicion.getCharPositionInLine() + 1);
    }
}
