package com.usac.codexlatinus.pila;

import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.ErrorNode;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeListener;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class RegistradorPila implements ParseTreeListener {

    /** Tope de estados guardados, para no gastar memoria con archivos grandes. */
    public static final int MAX_ESTADOS = 4000;

    private final String[] nombresReglas;

    private final List<EstadoPila> estados = new ArrayList<>();
    private final List<String> pila = new ArrayList<>();

    /** Por cada regla abierta, el tamaño que tenia la pila al entrar. */
    private final Deque<Integer> marcadores = new ArrayDeque<>();

    private boolean truncado = false;

    public RegistradorPila(Parser parser) {
        this.nombresReglas = parser.getRuleNames();
    }

    /** Recorre el arbol y devuelve la secuencia completa de estados. */
    public static List<EstadoPila> registrar(Parser parser, ParseTree arbol) {
        RegistradorPila registrador = new RegistradorPila(parser);
        new ParseTreeWalker().walk(registrador, arbol);
        registrador.aceptar();
        return registrador.getEstados();
    }

    public List<EstadoPila> getEstados() { return estados; }
    public boolean estaTruncado()        { return truncado; }

    /* Listener */

    @Override
    public void enterEveryRule(ParserRuleContext ctx) {
        // Se anota hasta donde llegaba la pila: al cerrar la regla, todo lo que
        // se apilo despues de esta marca es lo que la regla consumio.
        marcadores.push(pila.size());
    }

    @Override
    public void visitTerminal(TerminalNode nodo) {
        Token token = nodo.getSymbol();
        if (token.getType() == Token.EOF) {
            return;
        }
        pila.add(token.getText());
        agregar(EstadoPila.Operacion.SHIFT, "'" + token.getText() + "'", token.getLine());
    }

    @Override
    public void visitErrorNode(ErrorNode nodo) {
        Token token = nodo.getSymbol();
        agregar(EstadoPila.Operacion.ERROR,
                "token inesperado '" + token.getText() + "'", token.getLine());
    }

    @Override
    public void exitEveryRule(ParserRuleContext ctx) {
        int base = marcadores.isEmpty() ? 0 : marcadores.pop();
        String regla = nombreDe(ctx);

        // Se desapila lo que la regla consumio.
        List<String> consumidos = new ArrayList<>(pila.subList(base, pila.size()));
        while (pila.size() > base) {
            pila.remove(pila.size() - 1);
        }

        // Y se apila la regla en su lugar.
        pila.add(regla);

        String detalle = consumidos.isEmpty()
                ? regla + " -> (vacio)"
                : regla + " -> " + String.join(" ", consumidos);

        agregar(EstadoPila.Operacion.REDUCE, detalle, ctx.getStart().getLine());
    }



    private void aceptar() {
        agregar(EstadoPila.Operacion.ACEPTAR, "programa reconocido", 0);
    }

    private void agregar(EstadoPila.Operacion operacion, String detalle, int linea) {
        if (estados.size() >= MAX_ESTADOS) {
            truncado = true;
            return;
        }
        estados.add(new EstadoPila(estados.size() + 1, operacion, detalle, pila, linea));
    }

    private String nombreDe(ParserRuleContext ctx) {
        int indice = ctx.getRuleIndex();
        return indice >= 0 && indice < nombresReglas.length
                ? nombresReglas[indice]
                : "regla" + indice;
    }
}
