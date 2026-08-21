package com.usac.codexlatinus.semantico;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Programa;
import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.declaraciones.*;
import com.usac.codexlatinus.ast.expresiones.*;
import com.usac.codexlatinus.ast.instrucciones.*;
import com.usac.codexlatinus.errores.ListaErrores;
import com.usac.codexlatinus.simbolos.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Analisis semantico: llena la tabla de simbolos y verifica tipos.
 *
 * Devuelve Tipo en cada visita: para las expresiones es el tipo del valor, y
 * para las instrucciones es VACIO. Cuando algo falla se devuelve Tipo.ERROR,
 * que el resto del analisis deja pasar en silencio para no encadenar un error
 * detras de otro por la misma causa.
 *
 * El recorrido se hace en dos pasadas sobre las declaraciones globales:
 *   1. structuras y firmas de funciones
 *   2. valores iniciales y cuerpos
 * Asi una funcion puede llamar a otra declarada mas abajo, y una variable puede
 * usar una structura sin importar el orden en que aparezcan.
 */
public class AnalizadorSemantico implements Visitante<Tipo> {

    /**
     * El enunciado dice que el textum "solo se puede concatenar con los otros
     * (con una suma)", lo que dejaria fuera incluso comparar dos textum con ==.
     * Se sigue esa regla al pie de la letra; si el auxiliar aclara que si se
     * pueden comparar, basta con poner esto en true.
     */
    private static final boolean PERMITIR_COMPARAR_TEXTUM = false;

    private final ListaErrores errores;
    private final TablaSimbolos tabla = new TablaSimbolos();

    /** Funcion que se esta analizando, para validar los reddere. */
    private Funcion funcionActual;

    /** Cuantos ciclos hay abiertos, para validar perge e interrumpe. */
    private int ciclosAbiertos = 0;

    /** True mientras se analiza el cuerpo de una estructura de control. */
    private boolean dentroDeControl = false;

    public AnalizadorSemantico(ListaErrores errores) {
        this.errores = errores;
    }

    public TablaSimbolos getTabla() {
        return tabla;
    }

    /* ====================== RECORRIDO PRINCIPAL ====================== */

    @Override
    public Tipo visitarPrograma(Programa nodo) {
        // --- Pasada 1: structuras (para que las variables puedan usarlas) ---
        for (Nodo declaracion : nodo.getDeclaracionesGlobales()) {
            if (declaracion instanceof DeclaracionStructura structura) {
                registrarStructura(structura);
            }
        }

        // --- Pasada 2: firmas de funciones (permite llamadas hacia adelante) ---
        for (Funcion funcion : nodo.getFunciones()) {
            registrarFirmaFuncion(funcion);
        }

        // --- Pasada 3: variables y arreglos globales ---
        for (Nodo declaracion : nodo.getDeclaracionesGlobales()) {
            if (!(declaracion instanceof DeclaracionStructura)) {
                declaracion.aceptar(this);
            }
        }

        // --- Pasada 4: cuerpos de las funciones ---
        for (Funcion funcion : nodo.getFunciones()) {
            funcion.aceptar(this);
        }

        // --- Pasada 5: cuerpo principal ---
        revisarCodigoNoRastreable(nodo.getPrincipal());
        for (Instruccion instruccion : nodo.getPrincipal()) {
            ((Nodo) instruccion).aceptar(this);
        }

        return Tipo.VACIO;
    }

    /* ========================== STRUCTURAS =========================== */

    private void registrarStructura(DeclaracionStructura nodo) {
        SimboloStructura simbolo = new SimboloStructura(
                nodo.getNombre(), nodo.getLinea(), nodo.getColumna());

        for (CampoStructura campo : nodo.getCampos()) {
            if (!simbolo.agregarCampo(campo)) {
                error(campo.getNombre(),
                        "El atributo '" + campo.getNombre() + "' esta repetido en la structura '"
                                + nodo.getNombre() + "'",
                        campo.getLinea(), campo.getColumna());
            }
        }

        if (!tabla.declararStructura(simbolo)) {
            error(nodo.getNombre(),
                    "Ya existe una structura llamada '" + nodo.getNombre() + "'",
                    nodo.getLinea(), nodo.getColumna());
        }

        // Los tipos de los atributos deben existir.
        for (CampoStructura campo : nodo.getCampos()) {
            verificarTipoExiste(campo.getTipo(), campo.getLinea(), campo.getColumna());
        }
    }

    @Override
    public Tipo visitarDeclaracionStructura(DeclaracionStructura nodo) {
        // Las globales ya se registraron en la pasada 1; esto atiende las locales.
        if (!tabla.existeStructura(nodo.getNombre())) {
            registrarStructura(nodo);
        }
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarCampoStructura(CampoStructura nodo) {
        return nodo.getTipoCompleto();
    }

    /* =========================== FUNCIONES =========================== */

    private void registrarFirmaFuncion(Funcion nodo) {
        List<SimboloVariable> parametros = new ArrayList<>();
        for (Parametro parametro : nodo.getParametros()) {
            verificarTipoExiste(parametro.getTipo(), parametro.getLinea(), parametro.getColumna());
            parametros.add(SimboloVariable.parametro(parametro.getNombre(), parametro.getTipo(),
                    parametro.getLinea(), parametro.getColumna()));
        }

        if (!nodo.esActio()) {
            verificarTipoExiste(nodo.getTipoRetorno(), nodo.getLinea(), nodo.getColumna());
        }

        SimboloFuncion simbolo = new SimboloFuncion(nodo.getNombre(), nodo.getTipoRetorno(),
                parametros, nodo.getLinea(), nodo.getColumna());

        if (!tabla.declarar(simbolo)) {
            error(nodo.getNombre(),
                    "Ya existe una funcion o variable llamada '" + nodo.getNombre() + "'",
                    nodo.getLinea(), nodo.getColumna());
        }
    }

    @Override
    public Tipo visitarFuncion(Funcion nodo) {
        Funcion anterior = funcionActual;
        funcionActual = nodo;

        tabla.abrirAmbito("funcion " + nodo.getNombre());

        // Parametros
        for (Parametro parametro : nodo.getParametros()) {
            SimboloVariable simbolo = SimboloVariable.parametro(parametro.getNombre(),
                    parametro.getTipo(), parametro.getLinea(), parametro.getColumna());
            if (!tabla.declarar(simbolo)) {
                error(parametro.getNombre(),
                        "El parametro '" + parametro.getNombre() + "' esta repetido",
                        parametro.getLinea(), parametro.getColumna());
            }
        }

        // Declaraciones del bloque VARIABILES[ ]
        for (Nodo declaracion : nodo.getDeclaracionesLocales()) {
            declaracion.aceptar(this);
        }

        // Cuerpo
        revisarCodigoNoRastreable(nodo.getCuerpo());
        for (Instruccion instruccion : nodo.getCuerpo()) {
            ((Nodo) instruccion).aceptar(this);
        }

        // Una funcion con retorno debe retornar por todos los caminos.
        if (!nodo.esActio() && !siempreRetorna(nodo.getCuerpo())) {
            error(nodo.getNombre(),
                    "La funcion '" + nodo.getNombre() + "' no retorna un valor en todos los caminos posibles",
                    nodo.getLinea(), nodo.getColumna());
        }

        tabla.cerrarAmbito();
        funcionActual = anterior;
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarParametro(Parametro nodo) {
        return nodo.getTipo();
    }

    /* ========================= DECLARACIONES ========================= */

    @Override
    public Tipo visitarDeclaracionVariable(DeclaracionVariable nodo) {
        if (dentroDeControl) {
            error(nodo.getNombre(),
                    "No se pueden declarar variables dentro de estructuras de control; "
                            + "las declaraciones van en el bloque VARIABILES",
                    nodo.getLinea(), nodo.getColumna());
        }

        verificarTipoExiste(nodo.getTipo(), nodo.getLinea(), nodo.getColumna());

        if (nodo.getValor() != null) {
            Tipo tipoValor = nodo.getValor().aceptar(this);
            verificarAsignable(nodo.getTipo(), tipoValor, nodo.getNombre(),
                    "la variable '" + nodo.getNombre() + "'",
                    nodo.getValor().getLinea(), nodo.getValor().getColumna());
        }

        SimboloVariable simbolo = SimboloVariable.variable(nodo.getNombre(), nodo.getTipo(),
                nodo.getValor() != null, nodo.getLinea(), nodo.getColumna());

        if (!tabla.declarar(simbolo)) {
            error(nodo.getNombre(),
                    "Ya existe '" + nodo.getNombre() + "' en este ambito",
                    nodo.getLinea(), nodo.getColumna());
        }
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarDeclaracionArreglo(DeclaracionArreglo nodo) {
        if (dentroDeControl) {
            error(nodo.getNombre(),
                    "No se pueden declarar arreglos dentro de estructuras de control",
                    nodo.getLinea(), nodo.getColumna());
        }

        verificarTipoExiste(nodo.getTipoElemento(), nodo.getLinea(), nodo.getColumna());

        // La dimension debe ser numerus.
        Tipo tipoDimension = nodo.getDimension() == null
                ? Tipo.ERROR : nodo.getDimension().aceptar(this);
        if (!tipoDimension.esError() && tipoDimension.getBase() != Tipo.Base.NUMERUS) {
            error(nodo.getNombre(),
                    "La dimension del arreglo debe ser numerus, se recibio " + tipoDimension,
                    nodo.getLinea(), nodo.getColumna());
        }

        Integer dimension = EvaluadorConstantes.evaluar(nodo.getDimension());
        if (dimension != null && dimension <= 0) {
            error(nodo.getNombre(),
                    "La dimension del arreglo debe ser mayor que cero, se recibio " + dimension,
                    nodo.getLinea(), nodo.getColumna());
        }

        // Los valores iniciales deben calzar en tipo y en cantidad.
        if (nodo.tieneValores()) {
            for (Expresion valor : nodo.getValores()) {
                Tipo tipoValor = valor.aceptar(this);
                verificarAsignable(nodo.getTipoElemento(), tipoValor, nodo.getNombre(),
                        "un elemento del arreglo '" + nodo.getNombre() + "'",
                        valor.getLinea(), valor.getColumna());
            }
            if (dimension != null && nodo.getValores().size() != dimension) {
                error(nodo.getNombre(),
                        "El arreglo '" + nodo.getNombre() + "' se declaro de " + dimension
                                + " elementos pero se inicializo con " + nodo.getValores().size(),
                        nodo.getLinea(), nodo.getColumna());
            }
        }

        SimboloVariable simbolo = SimboloVariable.arreglo(nodo.getNombre(), nodo.getTipoElemento(),
                dimension, nodo.tieneValores(), nodo.getLinea(), nodo.getColumna());

        if (!tabla.declarar(simbolo)) {
            error(nodo.getNombre(),
                    "Ya existe '" + nodo.getNombre() + "' en este ambito",
                    nodo.getLinea(), nodo.getColumna());
        }
        return Tipo.VACIO;
    }

    /* ========================= INSTRUCCIONES ========================= */

    @Override
    public Tipo visitarAsignacion(Asignacion nodo) {
        Tipo tipoDestino = nodo.getDestino().aceptar(this);
        Tipo tipoValor = nodo.getValor().aceptar(this);

        if (!tipoDestino.esError() && !tipoValor.esError()) {
            verificarAsignable(tipoDestino, tipoValor, nodo.getDestino().getNombreBase(),
                    "'" + nodo.getDestino().getNombreBase() + "'",
                    nodo.getLinea(), nodo.getColumna());
        }

        SimboloVariable variable = tabla.buscarVariable(nodo.getDestino().getNombreBase());
        if (variable != null) {
            variable.marcarInicializada();
        }
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarSi(Si nodo) {
        for (Rama rama : nodo.getRamas()) {
            rama.aceptar(this);
        }
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarRama(Rama nodo) {
        if (nodo.getCondicion() != null) {
            verificarCondicion(nodo.getCondicion(), "si");
        }
        analizarBloque("si", nodo.getCuerpo(), false);
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarDum(Dum nodo) {
        verificarCondicion(nodo.getCondicion(), "dum");
        analizarBloque("dum", nodo.getCuerpo(), true);
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarFacere(Facere nodo) {
        analizarBloque("facere", nodo.getCuerpo(), true);
        verificarCondicion(nodo.getCondicion(), "facere...dum");
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarPer(Per nodo) {
        // El iterador vive en su propio ambito, no se filtra hacia afuera.
        tabla.abrirAmbito("per");

        if (nodo.getInicializacion() != null) {
            boolean anterior = dentroDeControl;
            dentroDeControl = false;   // declarar el iterador aqui si es valido
            nodo.getInicializacion().aceptar(this);
            dentroDeControl = anterior;
        }

        verificarCondicion(nodo.getCondicion(), "per");

        if (nodo.getActualizacion() != null) {
            nodo.getActualizacion().aceptar(this);
        }

        boolean anteriorControl = dentroDeControl;
        dentroDeControl = true;
        ciclosAbiertos++;
        revisarCodigoNoRastreable(nodo.getCuerpo());
        for (Instruccion instruccion : nodo.getCuerpo()) {
            ((Nodo) instruccion).aceptar(this);
        }
        ciclosAbiertos--;
        dentroDeControl = anteriorControl;

        tabla.cerrarAmbito();
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarControlCiclo(ControlCiclo nodo) {
        if (ciclosAbiertos == 0) {
            error(nodo.getEtiqueta(),
                    "'" + nodo.getEtiqueta() + "' solo se puede usar dentro de un ciclo",
                    nodo.getLinea(), nodo.getColumna());
        }
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarReddere(Reddere nodo) {
        if (funcionActual == null) {
            error("reddere", "'reddere' solo se puede usar dentro de una funcion",
                    nodo.getLinea(), nodo.getColumna());
            return Tipo.VACIO;
        }

        if (funcionActual.esActio()) {
            if (nodo.tieneValor()) {
                error("reddere",
                        "La funcion actio '" + funcionActual.getNombre()
                                + "' no debe retornar ningun valor",
                        nodo.getLinea(), nodo.getColumna());
            }
            return Tipo.VACIO;
        }

        if (!nodo.tieneValor()) {
            error("reddere",
                    "La funcion '" + funcionActual.getNombre() + "' debe retornar un valor de tipo "
                            + funcionActual.getTipoRetorno(),
                    nodo.getLinea(), nodo.getColumna());
            return Tipo.VACIO;
        }

        Tipo tipoValor = nodo.getValor().aceptar(this);
        verificarAsignable(funcionActual.getTipoRetorno(), tipoValor, "reddere",
                "el retorno de '" + funcionActual.getNombre() + "'",
                nodo.getLinea(), nodo.getColumna());
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarImprimir(Imprimir nodo) {
        for (Expresion valor : nodo.getValores()) {
            Tipo tipo = valor.aceptar(this);
            if (!tipo.esError() && !tipo.esPrimitivo()) {
                error("imprimir",
                        "Solo se pueden imprimir valores primitivos, se recibio " + tipo,
                        valor.getLinea(), valor.getColumna());
            }
        }
        return Tipo.VACIO;
    }

    @Override
    public Tipo visitarLeer(Leer nodo) {
        if (nodo.tieneDestino()) {
            Tipo tipo = nodo.getDestino().aceptar(this);
            if (!tipo.esError() && !tipo.esPrimitivo()) {
                error("leer",
                        "Solo se puede leer sobre una variable de tipo primitivo, se recibio " + tipo,
                        nodo.getLinea(), nodo.getColumna());
            }
            SimboloVariable variable = tabla.buscarVariable(nodo.getDestino().getNombreBase());
            if (variable != null) {
                variable.marcarInicializada();
            }
        }
        return Tipo.VACIO;
    }

    /* ========================== EXPRESIONES ========================== */

    @Override
    public Tipo visitarLiteral(Literal nodo) {
        return nodo.getTipo();
    }

    @Override
    public Tipo visitarOperacionBinaria(OperacionBinaria nodo) {
        Tipo izquierda = nodo.getIzquierda().aceptar(this);
        Tipo derecha = nodo.getDerecha().aceptar(this);
        Tipo resultado = calcularTipoBinaria(nodo, izquierda, derecha);
        nodo.setTipoCalculado(resultado);
        return resultado;
    }

    private Tipo calcularTipoBinaria(OperacionBinaria nodo, Tipo izquierda, Tipo derecha) {
        if (izquierda.esError() || derecha.esError()) {
            return Tipo.ERROR;
        }

        Operador operador = nodo.getOperador();

        // Solo los primitivos se pueden operar.
        if (!izquierda.esPrimitivo() || !derecha.esPrimitivo()) {
            error(operador.getSimbolo(),
                    "No se puede aplicar '" + operador.getSimbolo() + "' entre "
                            + izquierda + " y " + derecha + "; solo se operan valores primitivos",
                    nodo.getLinea(), nodo.getColumna());
            return Tipo.ERROR;
        }

        boolean hayTextum = izquierda.getBase() == Tipo.Base.TEXTUM
                || derecha.getBase() == Tipo.Base.TEXTUM;

        switch (operador.getCategoria()) {

            case ARITMETICO -> {
                // La suma con textum se convierte en concatenacion.
                if (operador == Operador.SUMA && hayTextum) {
                    return Tipo.TEXTUM;
                }
                if (hayTextum) {
                    error(operador.getSimbolo(),
                            "El textum solo se puede concatenar con '+', no se puede usar '"
                                    + operador.getSimbolo() + "'",
                            nodo.getLinea(), nodo.getColumna());
                    return Tipo.ERROR;
                }
                return Tipo.dominante(izquierda, derecha);
            }

            case RELACIONAL -> {
                boolean comparacionDeIgualdad =
                        operador == Operador.IGUAL_QUE || operador == Operador.DIFERENTE;

                if (hayTextum && !(PERMITIR_COMPARAR_TEXTUM && comparacionDeIgualdad)) {
                    error(operador.getSimbolo(),
                            "El textum solo se puede concatenar con '+', no se puede comparar con '"
                                    + operador.getSimbolo() + "'",
                            nodo.getLinea(), nodo.getColumna());
                    return Tipo.ERROR;
                }
                return Tipo.BOOL;
            }

            case LOGICO -> {
                if (izquierda.getBase() != Tipo.Base.BOOL || derecha.getBase() != Tipo.Base.BOOL) {
                    error(operador.getSimbolo(),
                            "El operador '" + operador.getSimbolo()
                                    + "' requiere dos valores bool, se recibio "
                                    + izquierda + " y " + derecha,
                            nodo.getLinea(), nodo.getColumna());
                    return Tipo.ERROR;
                }
                return Tipo.BOOL;
            }
        }
        return Tipo.ERROR;
    }

    @Override
    public Tipo visitarOperacionUnaria(OperacionUnaria nodo) {
        Tipo operando = nodo.getOperando().aceptar(this);
        Tipo resultado = Tipo.ERROR;

        if (operando.esError()) {
            resultado = Tipo.ERROR;

        } else if (nodo.getOperador() == Operador.NON) {
            if (operando.getBase() != Tipo.Base.BOOL) {
                error("non", "'non' requiere un valor bool, se recibio " + operando,
                        nodo.getLinea(), nodo.getColumna());
            } else {
                resultado = Tipo.BOOL;
            }

        } else {   // menos unario
            if (operando.getBase() != Tipo.Base.NUMERUS
                    && operando.getBase() != Tipo.Base.DECIMALIS) {
                error("-", "El menos unario requiere numerus o decimalis, se recibio " + operando,
                        nodo.getLinea(), nodo.getColumna());
            } else {
                resultado = operando;
            }
        }

        nodo.setTipoCalculado(resultado);
        return resultado;
    }

    @Override
    public Tipo visitarAcceso(Acceso nodo) {
        Simbolo simbolo = tabla.buscar(nodo.getNombreBase());

        if (simbolo == null) {
            error(nodo.getNombreBase(),
                    "La variable '" + nodo.getNombreBase() + "' no ha sido declarada",
                    nodo.getLinea(), nodo.getColumna());
            nodo.setTipoCalculado(Tipo.ERROR);
            return Tipo.ERROR;
        }

        if (simbolo instanceof SimboloFuncion) {
            error(nodo.getNombreBase(),
                    "'" + nodo.getNombreBase() + "' es una funcion; para llamarla usa parentesis",
                    nodo.getLinea(), nodo.getColumna());
            nodo.setTipoCalculado(Tipo.ERROR);
            return Tipo.ERROR;
        }

        Tipo tipoActual = simbolo.getTipo();
        Integer dimensionActual = simbolo instanceof SimboloVariable variable
                ? variable.getDimension() : null;

        // Se recorre la cadena de sufijos resolviendo tipo a tipo.
        for (Sufijo sufijo : nodo.getSufijos()) {

            if (sufijo instanceof SufijoIndice indice) {
                Tipo resuelto = resolverIndice(nodo, indice, tipoActual, dimensionActual);
                if (resuelto.esError()) {
                    nodo.setTipoCalculado(Tipo.ERROR);
                    return Tipo.ERROR;
                }
                tipoActual = resuelto;
                dimensionActual = null;   // ya se consumio la dimension conocida

            } else if (sufijo instanceof SufijoAtributo atributo) {
                Tipo resuelto = resolverAtributo(atributo, tipoActual);
                if (resuelto.esError()) {
                    nodo.setTipoCalculado(Tipo.ERROR);
                    return Tipo.ERROR;
                }
                tipoActual = resuelto;
                dimensionActual = null;
            }
        }

        nodo.setTipoCalculado(tipoActual);
        return tipoActual;
    }

    /** Resuelve un eslabon '[expr]': valida que sea arreglo y revisa el rango. */
    private Tipo resolverIndice(Acceso acceso, SufijoIndice sufijo,
                                Tipo tipoActual, Integer dimensionConocida) {
        Tipo tipoIndice = sufijo.getIndice().aceptar(this);

        if (!tipoIndice.esError() && tipoIndice.getBase() != Tipo.Base.NUMERUS) {
            error("[]", "El indice de un arreglo debe ser numerus, se recibio " + tipoIndice,
                    sufijo.getLinea(), sufijo.getColumna());
        }

        if (!tipoActual.esArreglo()) {
            error(acceso.getNombreBase(),
                    "'" + acceso.getNombreBase() + "' no es un arreglo, no se puede indexar con []",
                    sufijo.getLinea(), sufijo.getColumna());
            return Tipo.ERROR;
        }

        // Solo se valida el rango cuando el indice se puede evaluar.
        Integer indice = EvaluadorConstantes.evaluar(sufijo.getIndice());
        if (indice != null) {
            if (indice < 0) {
                error("[]", "El indice " + indice + " es negativo; los arreglos empiezan en 0",
                        sufijo.getLinea(), sufijo.getColumna());
            } else if (dimensionConocida != null && indice >= dimensionConocida) {
                error("[]",
                        "El indice " + indice + " se sale del rango declarado (0 a "
                                + (dimensionConocida - 1) + ")",
                        sufijo.getLinea(), sufijo.getColumna());
            }
        }
        return tipoActual.getTipoElemento();
    }

    /** Resuelve un eslabon '.nombre': valida que el tipo sea structura y tenga el campo. */
    private Tipo resolverAtributo(SufijoAtributo sufijo, Tipo tipoActual) {
        if (!tipoActual.esStructura()) {
            error(sufijo.getNombre(),
                    "No se puede acceder a '." + sufijo.getNombre() + "' porque "
                            + tipoActual + " no es una structura",
                    sufijo.getLinea(), sufijo.getColumna());
            return Tipo.ERROR;
        }

        SimboloStructura structura = tabla.buscarStructura(tipoActual.getNombreStructura());
        if (structura == null) {
            error(sufijo.getNombre(),
                    "La structura '" + tipoActual.getNombreStructura() + "' no esta definida",
                    sufijo.getLinea(), sufijo.getColumna());
            return Tipo.ERROR;
        }

        CampoStructura campo = structura.getCampo(sufijo.getNombre());
        if (campo == null) {
            error(sufijo.getNombre(),
                    "La structura '" + structura.getNombre() + "' no tiene un atributo llamado '"
                            + sufijo.getNombre() + "'",
                    sufijo.getLinea(), sufijo.getColumna());
            return Tipo.ERROR;
        }
        return campo.getTipoCompleto();
    }

    @Override
    public Tipo visitarSufijoAtributo(SufijoAtributo nodo) {
        return Tipo.VACIO;   // se resuelve dentro de visitarAcceso
    }

    @Override
    public Tipo visitarSufijoIndice(SufijoIndice nodo) {
        return Tipo.VACIO;   // se resuelve dentro de visitarAcceso
    }

    @Override
    public Tipo visitarIncrementoDecremento(IncrementoDecremento nodo) {
        Tipo tipo = nodo.getDestino().aceptar(this);

        if (!tipo.esError()
                && tipo.getBase() != Tipo.Base.NUMERUS
                && tipo.getBase() != Tipo.Base.DECIMALIS) {
            error(nodo.getEtiqueta(),
                    "'" + nodo.getEtiqueta() + "' solo se aplica a numerus o decimalis, se recibio " + tipo,
                    nodo.getLinea(), nodo.getColumna());
            nodo.setTipoCalculado(Tipo.ERROR);
            return Tipo.ERROR;
        }

        nodo.setTipoCalculado(tipo);
        return tipo;
    }

    @Override
    public Tipo visitarLlamadaFuncion(LlamadaFuncion nodo) {
        SimboloFuncion funcion = tabla.buscarFuncion(nodo.getNombre());

        if (funcion == null) {
            error(nodo.getNombre(),
                    "La funcion '" + nodo.getNombre() + "' no ha sido declarada",
                    nodo.getLinea(), nodo.getColumna());
            // Igual se recorren los argumentos, para reportar errores dentro de ellos.
            for (Expresion argumento : nodo.getArgumentos()) {
                argumento.aceptar(this);
            }
            nodo.setTipoCalculado(Tipo.ERROR);
            return Tipo.ERROR;
        }

        if (nodo.getArgumentos().size() != funcion.getCantidadParametros()) {
            error(nodo.getNombre(),
                    "La funcion '" + nodo.getNombre() + "' espera "
                            + funcion.getCantidadParametros() + " argumento(s) y se enviaron "
                            + nodo.getArgumentos().size(),
                    nodo.getLinea(), nodo.getColumna());
        }

        int cantidad = Math.min(nodo.getArgumentos().size(), funcion.getCantidadParametros());
        for (int i = 0; i < nodo.getArgumentos().size(); i++) {
            Expresion argumento = nodo.getArgumentos().get(i);
            Tipo tipoArgumento = argumento.aceptar(this);
            if (i < cantidad) {
                SimboloVariable parametro = funcion.getParametros().get(i);
                verificarAsignable(parametro.getTipo(), tipoArgumento, parametro.getNombre(),
                        "el parametro '" + parametro.getNombre() + "'",
                        argumento.getLinea(), argumento.getColumna());
            }
        }

        nodo.setTipoCalculado(funcion.getTipoRetorno());
        return funcion.getTipoRetorno();
    }

    @Override
    public Tipo visitarLiteralStructura(LiteralStructura nodo) {
        if (nodo.getNombreTipo() == null) {
            // Aparece en una asignacion; el tipo lo impone el destino y se
            // valida alli. Aqui solo se recorren los valores.
            for (AsignacionCampo campo : nodo.getCampos()) {
                campo.getValor().aceptar(this);
            }
            nodo.setTipoCalculado(Tipo.ERROR);
            return Tipo.ERROR;
        }

        SimboloStructura structura = tabla.buscarStructura(nodo.getNombreTipo());
        if (structura == null) {
            error(nodo.getNombreTipo(),
                    "La structura '" + nodo.getNombreTipo() + "' no esta definida",
                    nodo.getLinea(), nodo.getColumna());
            nodo.setTipoCalculado(Tipo.ERROR);
            return Tipo.ERROR;
        }

        validarCamposDelLiteral(nodo, structura);
        Tipo resultado = Tipo.structura(structura.getNombre());
        nodo.setTipoCalculado(resultado);
        return resultado;
    }

    /**
     * El enunciado pide validar que todos los atributos tengan valor explicito y
     * del tipo adecuado, y que el orden no importe.
     */
    private void validarCamposDelLiteral(LiteralStructura nodo, SimboloStructura structura) {
        List<String> vistos = new ArrayList<>();

        for (AsignacionCampo asignacion : nodo.getCampos()) {
            CampoStructura campo = structura.getCampo(asignacion.getNombre());

            if (campo == null) {
                error(asignacion.getNombre(),
                        "La structura '" + structura.getNombre() + "' no tiene un atributo llamado '"
                                + asignacion.getNombre() + "'",
                        asignacion.getLinea(), asignacion.getColumna());
                asignacion.getValor().aceptar(this);
                continue;
            }

            if (vistos.contains(asignacion.getNombre())) {
                error(asignacion.getNombre(),
                        "El atributo '" + asignacion.getNombre() + "' se asigno mas de una vez",
                        asignacion.getLinea(), asignacion.getColumna());
            }
            vistos.add(asignacion.getNombre());

            Tipo tipoValor = tipoDelValorDeCampo(asignacion, campo);
            verificarAsignable(campo.getTipoCompleto(), tipoValor, asignacion.getNombre(),
                    "el atributo '" + asignacion.getNombre() + "'",
                    asignacion.getLinea(), asignacion.getColumna());
        }

        for (String nombreCampo : structura.getCampos().keySet()) {
            if (!vistos.contains(nombreCampo)) {
                error(nombreCampo,
                        "Falta asignar el atributo '" + nombreCampo + "' de la structura '"
                                + structura.getNombre() + "'; todos deben tener valor explicito",
                        nodo.getLinea(), nodo.getColumna());
            }
        }
    }

    /**
     * Caso especial de la reserva de arreglo con un tipo de usuario.
     *
     * 'animales: Animal[7]' es sintacticamente identico a leer un arreglo
     * llamado Animal, asi que la gramatica no puede distinguirlos. Aqui si:
     * si el campo fue declarado con 'series' y el nombre base corresponde a una
     * structura conocida, entonces es una reserva y no un acceso.
     */
    private Tipo tipoDelValorDeCampo(AsignacionCampo asignacion, CampoStructura campo) {
        Expresion valor = asignacion.getValor();

        if (campo.esArreglo()
                && valor instanceof Acceso acceso
                && acceso.pareceReservaDeArreglo()
                && tabla.existeStructura(acceso.getNombreBase())) {

            SufijoIndice indice = (SufijoIndice) acceso.getSufijos().get(0);
            Tipo tipoDimension = indice.getIndice().aceptar(this);

            if (!tipoDimension.esError() && tipoDimension.getBase() != Tipo.Base.NUMERUS) {
                error(acceso.getNombreBase(),
                        "La dimension del arreglo debe ser numerus, se recibio " + tipoDimension,
                        indice.getLinea(), indice.getColumna());
            }
            Tipo resultado = Tipo.arreglo(Tipo.structura(acceso.getNombreBase()));
            acceso.setTipoCalculado(resultado);
            return resultado;
        }

        return valor.aceptar(this);
    }

    @Override
    public Tipo visitarAsignacionCampo(AsignacionCampo nodo) {
        return nodo.getValor().aceptar(this);
    }

    @Override
    public Tipo visitarReservaArreglo(ReservaArreglo nodo) {
        Tipo tipoDimension = nodo.getDimension() == null
                ? Tipo.ERROR : nodo.getDimension().aceptar(this);

        if (!tipoDimension.esError() && tipoDimension.getBase() != Tipo.Base.NUMERUS) {
            error("[]", "La dimension del arreglo debe ser numerus, se recibio " + tipoDimension,
                    nodo.getLinea(), nodo.getColumna());
        }
        verificarTipoExiste(nodo.getTipoElemento(), nodo.getLinea(), nodo.getColumna());
        return Tipo.arreglo(nodo.getTipoElemento());
    }

    /* ===================== VALIDACIONES DE APOYO ===================== */

    /** La condicion de un si o de un ciclo debe ser estrictamente bool. */
    private void verificarCondicion(Expresion condicion, String contexto) {
        if (condicion == null) {
            return;
        }
        Tipo tipo = condicion.aceptar(this);
        if (!tipo.esError() && tipo.getBase() != Tipo.Base.BOOL) {
            error(contexto,
                    "La condicion de '" + contexto + "' debe ser bool, se recibio " + tipo,
                    condicion.getLinea(), condicion.getColumna());
        }
    }

    /**
     * Compatibilidad para asignar.
     *
     * Se permite ampliar dentro de la familia numerica (littera -> numerus ->
     * decimalis) porque el enunciado usa 'esto mi_float : decimalis 12.4;
     * mi_float = 17 / 2;' donde una division de numerus cae en un decimalis.
     * En cambio bool y textum exigen coincidencia exacta: no tiene sentido
     * meter un numero en un bool ni al reves.
     */
    private void verificarAsignable(Tipo destino, Tipo valor, String lexema, String queSeAsigna,
                                    int linea, int columna) {
        if (destino == null || valor == null || destino.esError() || valor.esError()) {
            return;
        }

        if (destino.equals(valor)) {
            return;
        }

        if (destino.esArreglo() || valor.esArreglo()
                || destino.esStructura() || valor.esStructura()) {
            error(lexema,
                    "No se puede asignar " + valor + " a " + queSeAsigna + " de tipo " + destino,
                    linea, columna);
            return;
        }

        boolean ambosNumericos =
                esFamiliaNumerica(destino) && esFamiliaNumerica(valor);

        if (ambosNumericos && valor.getJerarquia() <= destino.getJerarquia()) {
            return;   // ampliacion permitida
        }

        if (ambosNumericos) {
            error(lexema,
                    "No se puede asignar " + valor + " a " + queSeAsigna + " de tipo " + destino
                            + " porque se perderia informacion",
                    linea, columna);
            return;
        }

        error(lexema,
                "No se puede asignar " + valor + " a " + queSeAsigna + " de tipo " + destino,
                linea, columna);
    }

    /** littera, numerus y decimalis se pueden ampliar entre si; bool y textum no. */
    private boolean esFamiliaNumerica(Tipo tipo) {
        return switch (tipo.getBase()) {
            case LITTERA, NUMERUS, DECIMALIS -> true;
            default -> false;
        };
    }

    /** Un tipo definido por el usuario tiene que existir. */
    private void verificarTipoExiste(Tipo tipo, int linea, int columna) {
        if (tipo != null && tipo.esStructura() && !tabla.existeStructura(tipo.getNombreStructura())) {
            error(tipo.getNombreStructura(),
                    "El tipo '" + tipo.getNombreStructura() + "' no esta definido",
                    linea, columna);
        }
    }

    /** Abre un ambito, analiza el bloque y lo cierra. */
    private void analizarBloque(String nombreAmbito, List<Instruccion> cuerpo, boolean esCiclo) {
        tabla.abrirAmbito(nombreAmbito);

        boolean anterior = dentroDeControl;
        dentroDeControl = true;
        if (esCiclo) {
            ciclosAbiertos++;
        }

        revisarCodigoNoRastreable(cuerpo);
        for (Instruccion instruccion : cuerpo) {
            ((Nodo) instruccion).aceptar(this);
        }

        if (esCiclo) {
            ciclosAbiertos--;
        }
        dentroDeControl = anterior;
        tabla.cerrarAmbito();
    }

    /**
     * Codigo no rastreable: lo que viene despues de un reddere, un perge o un
     * interrumpe nunca se va a ejecutar. El enunciado lo pide explicitamente.
     */
    private void revisarCodigoNoRastreable(List<Instruccion> cuerpo) {
        for (int i = 0; i < cuerpo.size() - 1; i++) {
            Instruccion instruccion = cuerpo.get(i);
            if (!cortaElFlujo(instruccion)) {
                continue;
            }
            Nodo siguiente = (Nodo) cuerpo.get(i + 1);
            error(siguiente.getEtiqueta(),
                    "Codigo no rastreable: esta instruccion nunca se va a ejecutar porque "
                            + "arriba ya hay un " + descripcionDeCorte(instruccion),
                    siguiente.getLinea(), siguiente.getColumna());
            return;   // basta con reportar el primero de la lista
        }
    }

    private boolean cortaElFlujo(Instruccion instruccion) {
        if (instruccion instanceof Reddere) {
            return true;
        }
        // Un perge o interrumpe fuera de un ciclo ya es un error por si mismo;
        // marcar ademas lo que sigue como no rastreable seria encadenar errores
        // por la misma causa.
        if (instruccion instanceof ControlCiclo) {
            return ciclosAbiertos > 0;
        }
        return instruccion instanceof Si si && siempreRetornaSi(si);
    }

    private String descripcionDeCorte(Instruccion instruccion) {
        if (instruccion instanceof ControlCiclo control) {
            return "'" + control.getEtiqueta() + "'";
        }
        return "'reddere'";
    }

    /**
     * Determina si un bloque retorna por todos los caminos posibles.
     *
     * Los ciclos NO cuentan: su condicion podria ser falsa desde el inicio y el
     * cuerpo no ejecutarse nunca.
     */
    private boolean siempreRetorna(List<Instruccion> cuerpo) {
        for (Instruccion instruccion : cuerpo) {
            if (instruccion instanceof Reddere) {
                return true;
            }
            if (instruccion instanceof Si si && siempreRetornaSi(si)) {
                return true;
            }
        }
        return false;
    }

    /** Un si retorna siempre si TODAS sus ramas retornan y existe la rama por defecto. */
    private boolean siempreRetornaSi(Si si) {
        if (!si.tieneRamaPorDefecto()) {
            return false;
        }
        for (Rama rama : si.getRamas()) {
            if (!siempreRetorna(rama.getCuerpo())) {
                return false;
            }
        }
        return true;
    }

    private void error(String lexema, String descripcion, int linea, int columna) {
        errores.semantico(lexema, descripcion, linea, columna);
    }
}
