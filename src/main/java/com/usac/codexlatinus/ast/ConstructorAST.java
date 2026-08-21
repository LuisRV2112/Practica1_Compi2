package com.usac.codexlatinus.ast;

import com.usac.codexlatinus.ast.declaraciones.*;
import com.usac.codexlatinus.ast.expresiones.*;
import com.usac.codexlatinus.ast.instrucciones.*;
import com.usac.codexlatinus.parser.CodexLatinusBaseVisitor;
import com.usac.codexlatinus.parser.CodexLatinusParser;

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Convierte el parse tree de ANTLR en el AST propio.
 *
 * El parse tree de ANTLR guarda cada parentesis, cada punto y coma y un nivel
 * por cada grado de precedencia de las expresiones. Sirve para reconocer, pero
 * es imposible de graficar y muy incomodo de recorrer. Aqui se descarta todo
 * ese ruido y queda un arbol con un nodo por concepto del lenguaje.
 *
 * Devuelve Nodo en todos los metodos; quien llama castea al tipo que espera.
 */
public class ConstructorAST extends CodexLatinusBaseVisitor<Nodo> {

    /* ==================== PROGRAMA Y SECCIONES ======================== */

    @Override
    public Nodo visitPrograma(CodexLatinusParser.ProgramaContext ctx) {
        List<Nodo> globales = new ArrayList<>();
        List<Funcion> funciones = new ArrayList<>();
        List<Instruccion> principal = new ArrayList<>();

        if (ctx.seccionVariables() != null) {
            for (var declaracion : ctx.seccionVariables().declaracionGlobal()) {
                agregarSiNoEsNulo(globales, visit(declaracion));
            }
        }
        if (ctx.seccionMunera() != null) {
            for (var funcion : ctx.seccionMunera().funcion()) {
                Nodo nodo = visit(funcion);
                if (nodo instanceof Funcion f) {
                    funciones.add(f);
                }
            }
        }
        for (var instruccion : ctx.seccionMaior().instruccion()) {
            agregarInstruccion(principal, visit(instruccion));
        }

        return new Programa(globales, funciones, principal, 1, 1);
    }

    @Override
    public Nodo visitDeclaracionGlobal(CodexLatinusParser.DeclaracionGlobalContext ctx) {
        return visitChildren(ctx);
    }

    // Nota: no se sobrescribe visitInstruccion porque todas las alternativas de
    // esa regla estan etiquetadas y ANTLR no genera el metodo base. Cada
    // etiqueta (instSi, instDum, ...) cae en visitChildren, que baja a la
    // subregla y devuelve su nodo gracias a aggregateResult.

    /* ======================== ESTRUCTURAS ============================= */

    @Override
    public Nodo visitDeclStructura(CodexLatinusParser.DeclStructuraContext ctx) {
        List<CampoStructura> campos = new ArrayList<>();
        for (var campo : ctx.campoStructura()) {
            Nodo nodo = visit(campo);
            if (nodo instanceof CampoStructura c) {
                campos.add(c);
            }
        }
        return new DeclaracionStructura(ctx.ID().getText(), campos,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitCampoSimple(CodexLatinusParser.CampoSimpleContext ctx) {
        return new CampoStructura(ctx.ID().getText(), tipoDe(ctx.tipo()), false,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitCampoSeries(CodexLatinusParser.CampoSeriesContext ctx) {
        // La dimension NO se declara aqui, se da al crear la variable.
        return new CampoStructura(ctx.ID().getText(), tipoDe(ctx.tipo()), true,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitCampoBoolSinTipo(CodexLatinusParser.CampoBoolSinTipoContext ctx) {
        // ValidadorFormaBooleana ya reporto el error; se construye como bool
        // para que el resto del analisis siga sin caerse.
        return new CampoStructura(ctx.ID().getText(), Tipo.BOOL, false,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitLiteralStructura(CodexLatinusParser.LiteralStructuraContext ctx) {
        return construirLiteralStructura(ctx, null);
    }

    private LiteralStructura construirLiteralStructura(
            CodexLatinusParser.LiteralStructuraContext ctx, String nombreTipo) {
        List<AsignacionCampo> campos = new ArrayList<>();
        for (var campo : ctx.campoValor()) {
            Nodo nodo = visit(campo);
            if (nodo instanceof AsignacionCampo c) {
                campos.add(c);
            }
        }
        return new LiteralStructura(nombreTipo, campos, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitCampoValorExpr(CodexLatinusParser.CampoValorExprContext ctx) {
        return new AsignacionCampo(ctx.ID().getText(), expresion(ctx.expr()),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitCampoValorStructura(CodexLatinusParser.CampoValorStructuraContext ctx) {
        return new AsignacionCampo(ctx.ID().getText(),
                construirLiteralStructura(ctx.literalStructura(), null),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitCampoValorArregloPrim(CodexLatinusParser.CampoValorArregloPrimContext ctx) {
        // conteos: numerus[3]  -- reserva con tipo primitivo
        Tipo tipoElemento = Tipo.desdePalabra(ctx.tipoPrimitivo().getText());
        ReservaArreglo reserva = new ReservaArreglo(tipoElemento, expresion(ctx.expr()),
                linea(ctx), columna(ctx));
        return new AsignacionCampo(ctx.ID().getText(), reserva, linea(ctx), columna(ctx));
    }

    /* ======================= DECLARACIONES =========================== */

    @Override
    public Nodo visitVarSimple(CodexLatinusParser.VarSimpleContext ctx) {
        Expresion valor = ctx.expr() == null ? null : expresion(ctx.expr());
        return new DeclaracionVariable(ctx.ID().getText(), tipoDe(ctx.tipo()), valor,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitVarBoolSinTipo(CodexLatinusParser.VarBoolSinTipoContext ctx) {
        // Error ya reportado; se arma como bool para no frenar el analisis.
        boolean esVerum = ctx.VERUM() != null;
        Token token = esVerum ? ctx.VERUM().getSymbol() : ctx.FALSUS().getSymbol();
        Literal valor = new Literal(esVerum, Tipo.BOOL,
                token.getLine(), token.getCharPositionInLine() + 1);
        return new DeclaracionVariable(ctx.ID().getText(), Tipo.BOOL, valor,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitVarStructura(CodexLatinusParser.VarStructuraContext ctx) {
        // ctx.ID(0) es el nombre de la variable, ctx.ID(1) el de la structura.
        String nombreVariable = ctx.ID(0).getText();
        String nombreTipo = ctx.ID(1).getText();
        LiteralStructura literal = construirLiteralStructura(ctx.literalStructura(), nombreTipo);
        return new DeclaracionVariable(nombreVariable, Tipo.structura(nombreTipo), literal,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitArregloTipado(CodexLatinusParser.ArregloTipadoContext ctx) {
        List<Expresion> valores = valoresDeLista(ctx.listaValores());
        return new DeclaracionArreglo(ctx.ID().getText(), expresion(ctx.expr()),
                tipoDe(ctx.tipo()), valores, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitArregloSinTipo(CodexLatinusParser.ArregloSinTipoContext ctx) {
        // Error ya reportado; se asume bool, que era la intencion.
        List<Expresion> valores = valoresDeLista(ctx.listaValores());
        return new DeclaracionArreglo(ctx.ID().getText(), expresion(ctx.expr()),
                Tipo.BOOL, valores, linea(ctx), columna(ctx));
    }

    private List<Expresion> valoresDeLista(CodexLatinusParser.ListaValoresContext ctx) {
        List<Expresion> valores = new ArrayList<>();
        if (ctx == null) {
            return valores;
        }
        for (var valor : ctx.valorLista()) {
            if (valor.expr() != null) {
                valores.add(expresion(valor.expr()));
            } else if (valor.literalStructura() != null) {
                valores.add(construirLiteralStructura(valor.literalStructura(), null));
            }
        }
        return valores;
    }

    /* ========================= FUNCIONES ============================= */

    @Override
    public Nodo visitFuncionActio(CodexLatinusParser.FuncionActioContext ctx) {
        return new Funcion(
                ctx.ID().getText(),
                Tipo.VACIO,
                parametrosDe(ctx.parametros()),
                declaracionesLocalesDe(ctx.bloqueVariables()),
                instruccionesDe(ctx.instruccion()),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitFuncionRatio(CodexLatinusParser.FuncionRatioContext ctx) {
        return new Funcion(
                ctx.ID().getText(),
                tipoDe(ctx.tipo()),
                parametrosDe(ctx.parametros()),
                declaracionesLocalesDe(ctx.bloqueVariables()),
                instruccionesDe(ctx.instruccion()),
                linea(ctx), columna(ctx));
    }

    private List<Parametro> parametrosDe(CodexLatinusParser.ParametrosContext ctx) {
        List<Parametro> lista = new ArrayList<>();
        if (ctx == null) {
            return lista;
        }
        for (var parametro : ctx.parametro()) {
            lista.add(new Parametro(parametro.ID().getText(), tipoDe(parametro.tipo()),
                    linea(parametro), columna(parametro)));
        }
        return lista;
    }

    private List<Nodo> declaracionesLocalesDe(CodexLatinusParser.BloqueVariablesContext ctx) {
        List<Nodo> lista = new ArrayList<>();
        if (ctx == null) {
            return lista;
        }
        for (var declaracion : ctx.declStructura()) {
            agregarSiNoEsNulo(lista, visit(declaracion));
        }
        for (var declaracion : ctx.declArreglo()) {
            agregarSiNoEsNulo(lista, visit(declaracion));
        }
        for (var declaracion : ctx.declVariable()) {
            agregarSiNoEsNulo(lista, visit(declaracion));
        }
        return lista;
    }

    /* ======================== INSTRUCCIONES ========================== */

    @Override
    public Nodo visitAsignacionSimple(CodexLatinusParser.AsignacionSimpleContext ctx) {
        return new Asignacion(acceso(ctx.accesor()), expresion(ctx.expr()),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitAsignacionStructura(CodexLatinusParser.AsignacionStructuraContext ctx) {
        // El tipo del literal se deduce del destino en el analisis semantico.
        return new Asignacion(acceso(ctx.accesor()),
                construirLiteralStructura(ctx.literalStructura(), null),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitIncDec(CodexLatinusParser.IncDecContext ctx) {
        return new IncrementoDecremento(acceso(ctx.accesor()), ctx.INCR() != null,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitSentenciaSi(CodexLatinusParser.SentenciaSiContext ctx) {
        List<Rama> ramas = new ArrayList<>();

        // Rama principal: la condicion y el cuerpo que cuelgan directo del 'si'.
        ramas.add(new Rama(expresion(ctx.expr()), instruccionesDe(ctx.instruccion()),
                linea(ctx), columna(ctx)));

        for (var rama : ctx.ramaAliterSi()) {
            ramas.add(new Rama(expresion(rama.expr()), instruccionesDe(rama.instruccion()),
                    linea(rama), columna(rama)));
        }
        if (ctx.ramaAliter() != null) {
            var rama = ctx.ramaAliter();
            ramas.add(new Rama(null, instruccionesDe(rama.instruccion()),
                    linea(rama), columna(rama)));
        }
        return new Si(ramas, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitSentenciaDum(CodexLatinusParser.SentenciaDumContext ctx) {
        return new Dum(expresion(ctx.expr()), instruccionesDe(ctx.instruccion()),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitSentenciaFacere(CodexLatinusParser.SentenciaFacereContext ctx) {
        return new Facere(instruccionesDe(ctx.instruccion()), expresion(ctx.expr()),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitSentenciaPer(CodexLatinusParser.SentenciaPerContext ctx) {
        return new Per(
                visit(ctx.perInit()),
                expresion(ctx.expr()),
                visit(ctx.perActualizacion()),
                instruccionesDe(ctx.instruccion()),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitPerInitDecl(CodexLatinusParser.PerInitDeclContext ctx) {
        return new DeclaracionVariable(ctx.ID().getText(), tipoDe(ctx.tipo()),
                expresion(ctx.expr()), linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitPerInitAsig(CodexLatinusParser.PerInitAsigContext ctx) {
        return new Asignacion(acceso(ctx.accesor()), expresion(ctx.expr()),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitPerActIncDec(CodexLatinusParser.PerActIncDecContext ctx) {
        return visit(ctx.incDec());
    }

    @Override
    public Nodo visitPerActAsig(CodexLatinusParser.PerActAsigContext ctx) {
        return new Asignacion(acceso(ctx.accesor()), expresion(ctx.expr()),
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitInstPerge(CodexLatinusParser.InstPergeContext ctx) {
        return new ControlCiclo(false, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitInstInterrumpe(CodexLatinusParser.InstInterrumpeContext ctx) {
        return new ControlCiclo(true, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitReddere(CodexLatinusParser.ReddereContext ctx) {
        Expresion valor = ctx.expr() == null ? null : expresion(ctx.expr());
        return new Reddere(valor, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitImprimir(CodexLatinusParser.ImprimirContext ctx) {
        List<Expresion> valores = new ArrayList<>();
        for (var expr : ctx.expr()) {
            valores.add(expresion(expr));
        }
        return new Imprimir(valores, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitLeerVariable(CodexLatinusParser.LeerVariableContext ctx) {
        return new Leer(acceso(ctx.accesor()), linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitLeerSimple(CodexLatinusParser.LeerSimpleContext ctx) {
        return new Leer(null, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitLlamadaFuncion(CodexLatinusParser.LlamadaFuncionContext ctx) {
        List<Expresion> argumentos = new ArrayList<>();
        if (ctx.argumentos() != null) {
            for (var expr : ctx.argumentos().expr()) {
                argumentos.add(expresion(expr));
            }
        }
        return new LlamadaFuncion(ctx.ID().getText(), argumentos, linea(ctx), columna(ctx));
    }

    /* ========================= EXPRESIONES =========================== */

    @Override
    public Nodo visitExprAgrupacion(CodexLatinusParser.ExprAgrupacionContext ctx) {
        // Los parentesis ya cumplieron su funcion al fijar la precedencia
        // durante el parseo: no dejan nodo en el AST.
        return expresion(ctx.expr());
    }

    @Override
    public Nodo visitExprUnaria(CodexLatinusParser.ExprUnariaContext ctx) {
        Operador operador = ctx.NON() != null ? Operador.NON : Operador.NEGATIVO;
        return new OperacionUnaria(operador, expresion(ctx.expr()), linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitExprMulDiv(CodexLatinusParser.ExprMulDivContext ctx) {
        return binaria(ctx, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public Nodo visitExprSumRes(CodexLatinusParser.ExprSumResContext ctx) {
        return binaria(ctx, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public Nodo visitExprRelacional(CodexLatinusParser.ExprRelacionalContext ctx) {
        return binaria(ctx, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public Nodo visitExprIgualdad(CodexLatinusParser.ExprIgualdadContext ctx) {
        return binaria(ctx, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public Nodo visitExprAnd(CodexLatinusParser.ExprAndContext ctx) {
        return binaria(ctx, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public Nodo visitExprOr(CodexLatinusParser.ExprOrContext ctx) {
        return binaria(ctx, ctx.expr(0), ctx.expr(1));
    }

    /** El operador siempre es el hijo que queda entre las dos subexpresiones. */
    private Nodo binaria(ParserRuleContext ctx,
                         CodexLatinusParser.ExprContext izq,
                         CodexLatinusParser.ExprContext der) {
        String simbolo = ctx.getChild(1).getText();
        return new OperacionBinaria(expresion(izq), Operador.desdeSimbolo(simbolo),
                expresion(der), linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitExprIncDec(CodexLatinusParser.ExprIncDecContext ctx) {
        return new IncrementoDecremento(acceso(ctx.accesor()), ctx.INCR() != null,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitExprAccesor(CodexLatinusParser.ExprAccesorContext ctx) {
        return acceso(ctx.accesor());
    }

    @Override
    public Nodo visitExprLlamada(CodexLatinusParser.ExprLlamadaContext ctx) {
        return visit(ctx.llamadaFuncion());
    }

    @Override
    public Nodo visitExprEntero(CodexLatinusParser.ExprEnteroContext ctx) {
        return new Literal(Integer.parseInt(ctx.ENTERO().getText()), Tipo.NUMERUS,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitExprDecimal(CodexLatinusParser.ExprDecimalContext ctx) {
        return new Literal(Double.parseDouble(ctx.DECIMAL().getText()), Tipo.DECIMALIS,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitExprCadena(CodexLatinusParser.ExprCadenaContext ctx) {
        return new Literal(sinComillas(ctx.CADENA().getText()), Tipo.TEXTUM,
                linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitExprCaracter(CodexLatinusParser.ExprCaracterContext ctx) {
        String contenido = sinComillas(ctx.CARACTER().getText());
        char caracter = contenido.isEmpty() ? ' ' : contenido.charAt(0);
        return new Literal(caracter, Tipo.LITTERA, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitExprVerum(CodexLatinusParser.ExprVerumContext ctx) {
        return new Literal(true, Tipo.BOOL, linea(ctx), columna(ctx));
    }

    @Override
    public Nodo visitExprFalsus(CodexLatinusParser.ExprFalsusContext ctx) {
        return new Literal(false, Tipo.BOOL, linea(ctx), columna(ctx));
    }

    /* ========================== AUXILIARES =========================== */

    /** Construye un Acceso con toda su cadena de sufijos. */
    private Acceso acceso(CodexLatinusParser.AccesorContext ctx) {
        List<Sufijo> sufijos = new ArrayList<>();
        for (var sufijo : ctx.sufijoAcceso()) {
            if (sufijo instanceof CodexLatinusParser.SufijoAtributoContext atributo) {
                sufijos.add(new SufijoAtributo(atributo.ID().getText(),
                        linea(atributo), columna(atributo)));
            } else if (sufijo instanceof CodexLatinusParser.SufijoIndiceContext indice) {
                sufijos.add(new SufijoIndice(expresion(indice.expr()),
                        linea(indice), columna(indice)));
            }
        }
        return new Acceso(ctx.ID().getText(), sufijos, linea(ctx), columna(ctx));
    }

    private Expresion expresion(CodexLatinusParser.ExprContext ctx) {
        if (ctx == null) {
            return null;
        }
        Nodo nodo = visit(ctx);
        return nodo instanceof Expresion expresion ? expresion : null;
    }

    private Tipo tipoDe(CodexLatinusParser.TipoContext ctx) {
        return Tipo.desdePalabra(ctx.getText());
    }

    private List<Instruccion> instruccionesDe(List<CodexLatinusParser.InstruccionContext> lista) {
        List<Instruccion> instrucciones = new ArrayList<>();
        for (var contexto : lista) {
            agregarInstruccion(instrucciones, visit(contexto));
        }
        return instrucciones;
    }

    private void agregarInstruccion(List<Instruccion> lista, Nodo nodo) {
        if (nodo instanceof Instruccion instruccion) {
            lista.add(instruccion);
        }
    }

    private void agregarSiNoEsNulo(List<Nodo> lista, Nodo nodo) {
        if (nodo != null) {
            lista.add(nodo);
        }
    }

    /** Quita las comillas de apertura y cierre de un literal de texto o caracter. */
    private String sinComillas(String texto) {
        if (texto.length() < 2) {
            return texto;
        }
        return texto.substring(1, texto.length() - 1);
    }

    private int linea(ParserRuleContext ctx)   { return ctx.getStart().getLine(); }
    private int columna(ParserRuleContext ctx) { return ctx.getStart().getCharPositionInLine() + 1; }

    @Override
    protected Nodo aggregateResult(Nodo agregado, Nodo siguiente) {
        // visitChildren se queda con el primer hijo que produjo un nodo real.
        return agregado != null ? agregado : siguiente;
    }

    /** Evita que un TerminalNode suelto sobrescriba el resultado. */
    @Override
    public Nodo visitTerminal(TerminalNode nodo) {
        return null;
    }
}
