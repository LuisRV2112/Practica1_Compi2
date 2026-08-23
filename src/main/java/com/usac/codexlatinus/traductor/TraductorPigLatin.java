package com.usac.codexlatinus.traductor;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Programa;
import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.declaraciones.*;
import com.usac.codexlatinus.ast.expresiones.*;
import com.usac.codexlatinus.ast.instrucciones.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Traduce el programa a PigLatin RECORRIENDO EL AST.
 *
 * El enunciado es explicito en esto: "recorriendo el AST necesariamente, no se
 * aceptara una traduccion con replace o con regex". Por eso este traductor
 * implementa Visitante<String>: cada nodo sabe reconstruir su propio texto y va
 * traduciendo los identificadores y las palabras reservadas a medida que baja
 * por el arbol.
 *
 * Que se traduce y que no:
 *   - identificadores y palabras reservadas  -> PigLatin
 *   - << y >>                                -> %OINK_OINK y %OINK
 *   - simbolos, numeros y texto entre comillas -> quedan igual
 */
public class TraductorPigLatin implements Visitante<String> {

    private static final String SANGRIA = "    ";

    private int nivel = 0;

    /** Punto de entrada. */
    public String traducir(Programa programa) {
        if (programa == null) {
            return "";
        }
        nivel = 0;
        return programa.aceptar(this);
    }

    /* ========================== PROGRAMA ============================= */

    @Override
    public String visitarPrograma(Programa nodo) {
        StringBuilder salida = new StringBuilder();

        if (!nodo.getDeclaracionesGlobales().isEmpty()) {
            salida.append(palabra("VARIABILES")).append(">\n");
            for (Nodo declaracion : nodo.getDeclaracionesGlobales()) {
                salida.append(declaracion.aceptar(this)).append('\n');
            }
            salida.append('\n');
        }

        if (!nodo.getFunciones().isEmpty()) {
            salida.append(palabra("MUNERA")).append(">\n");
            for (Funcion funcion : nodo.getFunciones()) {
                salida.append(funcion.aceptar(this)).append("\n\n");
            }
        }

        salida.append(palabra("MAIOR")).append(">\n");
        for (Instruccion elemento : nodo.getPrincipal()) {
            salida.append(instruccion((Nodo) elemento)).append('\n');
        }

        salida.append('\n').append(palabra("FINIS")).append(";\n");
        return salida.toString();
    }

    /* ======================== DECLARACIONES ========================== */

    @Override
    public String visitarDeclaracionVariable(DeclaracionVariable nodo) {
        StringBuilder linea = new StringBuilder(sangria());
        linea.append(palabra("esto")).append(' ')
             .append(palabra(nodo.getNombre())).append(" : ")
             .append(tipo(nodo.getTipo()));

        if (nodo.getValor() != null) {
            linea.append(' ').append(nodo.getValor().aceptar(this));
        }

        // Un literal de structura cierra con '}' y no lleva punto y coma.
        if (!(nodo.getValor() instanceof LiteralStructura)) {
            linea.append(';');
        }
        return linea.toString();
    }

    @Override
    public String visitarDeclaracionArreglo(DeclaracionArreglo nodo) {
        StringBuilder linea = new StringBuilder(sangria());
        linea.append(palabra("series")).append(' ')
             .append(palabra(nodo.getNombre())).append('[')
             .append(nodo.getDimension() == null ? "" : nodo.getDimension().aceptar(this))
             .append("] : ")
             .append(tipo(nodo.getTipoElemento()));

        if (nodo.tieneValores()) {
            linea.append(" {").append(unirExpresiones(nodo.getValores())).append('}');
        }
        return linea.append(';').toString();
    }

    @Override
    public String visitarDeclaracionStructura(DeclaracionStructura nodo) {
        StringBuilder salida = new StringBuilder(sangria());
        salida.append(palabra("structura")).append(' ')
              .append(palabra(nodo.getNombre())).append(" {\n");

        nivel++;
        for (CampoStructura campo : nodo.getCampos()) {
            salida.append(campo.aceptar(this)).append('\n');
        }
        nivel--;

        return salida.append(sangria()).append("} ")
                     .append(palabra("finis")).append(';').toString();
    }

    @Override
    public String visitarCampoStructura(CampoStructura nodo) {
        return sangria()
                + palabra(nodo.esArreglo() ? "series" : "esto") + ' '
                + palabra(nodo.getNombre()) + " : "
                + tipo(nodo.getTipo()) + ';';
    }

    /* ========================== FUNCIONES ============================ */

    @Override
    public String visitarFuncion(Funcion nodo) {
        StringBuilder salida = new StringBuilder(sangria());

        if (nodo.esActio()) {
            salida.append(palabra("actio")).append(' ');
        } else {
            salida.append(palabra("ratio")).append(' ')
                  .append(tipo(nodo.getTipoRetorno())).append(' ');
        }

        salida.append(palabra(nodo.getNombre())).append('(');

        List<String> parametros = new ArrayList<>();
        for (Parametro parametro : nodo.getParametros()) {
            parametros.add(parametro.aceptar(this));
        }
        salida.append(String.join(", ", parametros)).append(") {\n");

        nivel++;
        // El bloque de variables locales conserva su forma VARIABILES[ ... ]
        salida.append(sangria()).append(palabra("VARIABILES")).append("[\n");
        nivel++;
        for (Nodo declaracion : nodo.getDeclaracionesLocales()) {
            salida.append(declaracion.aceptar(this)).append('\n');
        }
        nivel--;
        salida.append(sangria()).append("]\n");

        for (Instruccion elemento : nodo.getCuerpo()) {
            salida.append(instruccion((Nodo) elemento)).append('\n');
        }
        nivel--;

        return salida.append(sangria()).append("} ")
                     .append(palabra("finis")).append(';').toString();
    }

    @Override
    public String visitarParametro(Parametro nodo) {
        return palabra("esto") + ' ' + palabra(nodo.getNombre()) + " : " + tipo(nodo.getTipo());
    }

    /* ========================= INSTRUCCIONES ========================= */

    @Override
    public String visitarAsignacion(Asignacion nodo) {
        String linea = sangria()
                + nodo.getDestino().aceptar(this) + " = "
                + nodo.getValor().aceptar(this);

        return nodo.getValor() instanceof LiteralStructura ? linea : linea + ';';
    }

    @Override
    public String visitarSi(Si nodo) {
        StringBuilder salida = new StringBuilder();

        for (int i = 0; i < nodo.getRamas().size(); i++) {
            Rama rama = nodo.getRamas().get(i);

            if (i == 0) {
                salida.append(sangria()).append(palabra("si"))
                      .append(" (").append(rama.getCondicion().aceptar(this)).append(") {\n");
            } else if (rama.esRamaPorDefecto()) {
                salida.append(sangria()).append("} ").append(palabra("aliter")).append(" {\n");
            } else {
                salida.append(sangria()).append("} ").append(palabra("aliter"))
                      .append(" (").append(rama.getCondicion().aceptar(this)).append(") {\n");
            }

            salida.append(cuerpo(rama.getCuerpo()));
        }

        return salida.append(sangria()).append("} ")
                     .append(palabra("finis")).append(';').toString();
    }

    @Override
    public String visitarRama(Rama nodo) {
        return cuerpo(nodo.getCuerpo());   // el armado real esta en visitarSi
    }

    @Override
    public String visitarDum(Dum nodo) {
        return sangria() + palabra("dum")
                + " (" + nodo.getCondicion().aceptar(this) + ") {\n"
                + cuerpo(nodo.getCuerpo())
                + sangria() + "} " + palabra("finis") + ';';
    }

    @Override
    public String visitarFacere(Facere nodo) {
        return sangria() + palabra("facere") + " {\n"
                + cuerpo(nodo.getCuerpo())
                + sangria() + "} " + palabra("dum")
                + " (" + nodo.getCondicion().aceptar(this) + ");";
    }

    @Override
    public String visitarPer(Per nodo) {
        // La inicializacion y la actualizacion se generan sin sangria ni ';'
        // porque van dentro de los parentesis del per.
        String inicializacion = enLinea(nodo.getInicializacion());
        String actualizacion = enLinea(nodo.getActualizacion());

        return sangria() + palabra("per") + " ("
                + inicializacion + "; "
                + nodo.getCondicion().aceptar(this) + "; "
                + actualizacion + ") {\n"
                + cuerpo(nodo.getCuerpo())
                + sangria() + "} " + palabra("finis") + ';';
    }

    @Override
    public String visitarControlCiclo(ControlCiclo nodo) {
        return sangria() + palabra(nodo.esInterrumpe() ? "interrumpe" : "perge") + ';';
    }

    @Override
    public String visitarReddere(Reddere nodo) {
        String linea = sangria() + palabra("reddere");
        if (nodo.tieneValor()) {
            linea += ' ' + nodo.getValor().aceptar(this);
        }
        return linea + ';';
    }

    @Override
    public String visitarImprimir(Imprimir nodo) {
        StringBuilder linea = new StringBuilder(sangria());
        for (Expresion valor : nodo.getValores()) {
            linea.append(PigLatin.IMPRIMIR).append(' ').append(valor.aceptar(this)).append(' ');
        }
        return linea.toString().stripTrailing() + ';';
    }

    @Override
    public String visitarLeer(Leer nodo) {
        // La lectura es la unica instruccion sin punto y coma.
        if (nodo.tieneDestino()) {
            return sangria() + nodo.getDestino().aceptar(this) + ' ' + PigLatin.LEER;
        }
        return sangria() + PigLatin.LEER;
    }

    /* ========================== EXPRESIONES ========================== */

    @Override
    public String visitarLiteral(Literal nodo) {
        // verum y falsus son palabras reservadas: si se traducen.
        if (nodo.getTipo().getBase() == Tipo.Base.BOOL) {
            return palabra(Boolean.TRUE.equals(nodo.getValor()) ? "verum" : "falsus");
        }
        // Numeros, texto y caracteres quedan tal cual.
        return nodo.getTextoFuente();
    }

    @Override
    public String visitarOperacionBinaria(OperacionBinaria nodo) {
        return nodo.getIzquierda().aceptar(this)
                + ' ' + simbolo(nodo.getOperador()) + ' '
                + nodo.getDerecha().aceptar(this);
    }

    @Override
    public String visitarOperacionUnaria(OperacionUnaria nodo) {
        String operador = simbolo(nodo.getOperador());
        // 'non' es palabra, necesita espacio; el menos unario va pegado.
        String separador = nodo.getOperador() == Operador.NON ? " " : "";
        return operador + separador + nodo.getOperando().aceptar(this);
    }

    @Override
    public String visitarAcceso(Acceso nodo) {
        StringBuilder texto = new StringBuilder(palabra(nodo.getNombreBase()));
        for (Sufijo sufijo : nodo.getSufijos()) {
            texto.append(sufijo.aceptar(this));
        }
        return texto.toString();
    }

    @Override
    public String visitarSufijoAtributo(SufijoAtributo nodo) {
        return '.' + palabra(nodo.getNombre());
    }

    @Override
    public String visitarSufijoIndice(SufijoIndice nodo) {
        return '[' + nodo.getIndice().aceptar(this) + ']';
    }

    @Override
    public String visitarIncrementoDecremento(IncrementoDecremento nodo) {
        return nodo.getDestino().aceptar(this) + (nodo.esIncremento() ? "++" : "--");
    }

    @Override
    public String visitarLlamadaFuncion(LlamadaFuncion nodo) {
        return palabra(nodo.getNombre()) + '(' + unirExpresiones(nodo.getArgumentos()) + ')';
    }

    @Override
    public String visitarLiteralStructura(LiteralStructura nodo) {
        StringBuilder salida = new StringBuilder("{\n");

        nivel++;
        List<String> campos = new ArrayList<>();
        for (AsignacionCampo campo : nodo.getCampos()) {
            campos.add(sangria() + campo.aceptar(this));
        }
        salida.append(String.join(",\n", campos)).append('\n');
        nivel--;

        return salida.append(sangria()).append('}').toString();
    }

    @Override
    public String visitarAsignacionCampo(AsignacionCampo nodo) {
        return palabra(nodo.getNombre()) + ": " + nodo.getValor().aceptar(this);
    }

    @Override
    public String visitarReservaArreglo(ReservaArreglo nodo) {
        return tipo(nodo.getTipoElemento()) + '[' + nodo.getDimension().aceptar(this) + ']';
    }

    /* ========================== AUXILIARES =========================== */

    /** Traduce una palabra reservada o un identificador. */
    private String palabra(String texto) {
        return PigLatin.traducir(texto);
    }

    /** Traduce el nombre de un tipo, sea primitivo o definido por el usuario. */
    private String tipo(Tipo tipo) {
        if (tipo == null) {
            return "";
        }
        if (tipo.esArreglo()) {
            return tipo(tipo.getTipoElemento());
        }
        if (tipo.esStructura()) {
            return palabra(tipo.getNombreStructura());
        }
        // Los primitivos son palabras reservadas: numerus, decimalis, ...
        return palabra(tipo.toString());
    }

    /** Los simbolos no cambian; 'non' si, porque es palabra reservada. */
    private String simbolo(Operador operador) {
        return operador.esPalabraReservada()
                ? palabra(operador.getSimbolo())
                : operador.getSimbolo();
    }

    /**
     * Formatea un nodo cuando se usa como INSTRUCCION.
     *
     * IncrementoDecremento y LlamadaFuncion son Expresion e Instruccion a la
     * vez. Sus metodos visitar* generan la forma de expresion (x++), que es la
     * que se necesita dentro de un per o de una asignacion. Al usarse como
     * instruccion suelta les falta la sangria y el punto y coma, y eso es lo
     * que se agrega aqui.
     */
    private String instruccion(Nodo nodo) {
        String texto = nodo.aceptar(this);
        if (nodo instanceof IncrementoDecremento || nodo instanceof LlamadaFuncion) {
            return sangria() + texto + ';';
        }
        return texto;
    }

    private String sangria() {
        return SANGRIA.repeat(nivel);
    }

    /** Genera el cuerpo de un bloque, ya con la sangria de un nivel mas. */
    private String cuerpo(List<Instruccion> instrucciones) {
        nivel++;
        StringBuilder salida = new StringBuilder();
        for (Instruccion elemento : instrucciones) {
            salida.append(instruccion((Nodo) elemento)).append('\n');
        }
        nivel--;
        return salida.toString();
    }

    /**
     * Genera un nodo para ponerlo dentro de una linea: sin sangria al inicio y
     * sin el punto y coma del final. Se usa en las tres partes del ciclo per.
     */
    private String enLinea(Nodo nodo) {
        if (nodo == null) {
            return "";
        }
        int nivelAnterior = nivel;
        nivel = 0;
        String texto = nodo.aceptar(this).strip();
        nivel = nivelAnterior;

        return texto.endsWith(";") ? texto.substring(0, texto.length() - 1) : texto;
    }

    private String unirExpresiones(List<Expresion> expresiones) {
        List<String> partes = new ArrayList<>();
        for (Expresion expresion : expresiones) {
            partes.add(expresion.aceptar(this));
        }
        return String.join(", ", partes);
    }
}
