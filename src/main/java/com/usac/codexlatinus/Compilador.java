package com.usac.codexlatinus;

import com.usac.codexlatinus.errores.ErroresLexicos;
import com.usac.codexlatinus.errores.ErroresSintacticos;
import com.usac.codexlatinus.errores.ListaErrores;
import com.usac.codexlatinus.errores.ValidadorFormaBooleana;
import com.usac.codexlatinus.ast.ConstructorAST;
import com.usac.codexlatinus.ast.Programa;
import com.usac.codexlatinus.semantico.AnalizadorSemantico;
import com.usac.codexlatinus.simbolos.TablaSimbolos;
import com.usac.codexlatinus.traductor.TraductorPigLatin;
import com.usac.codexlatinus.pila.EstadoPila;
import com.usac.codexlatinus.pila.RegistradorPila;

import java.util.List;
import com.usac.codexlatinus.parser.CodexLatinusLexer;
import com.usac.codexlatinus.parser.CodexLatinusParser;

import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;

/**
 * Punto de entrada unico al compilador: lexico/sintactico con ANTLR4, AST propio,
 * analisis semantico y traduccion a PigLatin.
 */
public class Compilador {

    private final ListaErrores errores = new ListaErrores();
    private ParseTree arbolAntlr;
    private Programa ast;
    private TablaSimbolos tablaSimbolos;
    private List<EstadoPila> estadosPila = List.of();
    private CodexLatinusParser parser;

    /** Analiza el codigo fuente; los errores quedan en getErrores(). Devuelve true si no hubo errores. */
    public boolean analizar(String codigoFuente) {
        errores.limpiar();
        arbolAntlr = null;
        ast = null;
        tablaSimbolos = null;
        estadosPila = List.of();

        CharStream entrada = CharStreams.fromString(codigoFuente);

        CodexLatinusLexer lexer = new CodexLatinusLexer(entrada);
        lexer.removeErrorListeners();
        lexer.addErrorListener(new ErroresLexicos(errores));

        CommonTokenStream tokens = new CommonTokenStream(lexer);

        parser = new CodexLatinusParser(tokens);
        parser.removeErrorListeners();
        parser.addErrorListener(new ErroresSintacticos(errores));

        arbolAntlr = parser.programa();

        // Solo tiene sentido seguir si el parseo llego a buen puerto.
        if (errores.parseoExitoso()) {
            new ParseTreeWalker().walk(new ValidadorFormaBooleana(errores), arbolAntlr);
            estadosPila = RegistradorPila.registrar(parser, arbolAntlr);
            ast = (Programa) new ConstructorAST().visit(arbolAntlr);

            if (ast != null) {
                AnalizadorSemantico semantico = new AnalizadorSemantico(errores);
                ast.aceptar(semantico);
                tablaSimbolos = semantico.getTabla();
            }
        }

        errores.ordenar();
        return !errores.hayErrores();
    }

    /** AST propio. Null si el codigo no llego a parsear. */
    public Programa getAst() {
        return ast;
    }

    /** Tabla de simbolos resultante. Null si el codigo no llego a parsear. */
    public TablaSimbolos getTablaSimbolos() {
        return tablaSimbolos;
    }

    /** Traduce el programa a PigLatin recorriendo el AST; null si no hay AST. */
    public String traducirAPigLatin() {
        return ast == null ? null : new TraductorPigLatin().traducir(ast);
    }

    /** Estados de la pila de procesos, para la grafica paso a paso. */
    public List<EstadoPila> getEstadosPila() {
        return estadosPila;
    }

    public ListaErrores getErrores() {
        return errores;
    }

    /** Parse tree crudo de ANTLR. Sirve para depurar; el AST propio se construye aparte. */
    public ParseTree getArbolAntlr() {
        return arbolAntlr;
    }

    public CodexLatinusParser getParser() {
        return parser;
    }

    /** Representacion textual del parse tree, util mientras no exista el AST propio. */
    public String getArbolComoTexto() {
        if (arbolAntlr == null || parser == null) {
            return "(sin arbol)";
        }
        return arbolAntlr.toStringTree(parser);
    }
}