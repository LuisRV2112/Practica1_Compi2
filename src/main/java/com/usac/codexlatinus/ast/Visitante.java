package com.usac.codexlatinus.ast;

import com.usac.codexlatinus.ast.declaraciones.*;
import com.usac.codexlatinus.ast.expresiones.*;
import com.usac.codexlatinus.ast.instrucciones.*;

/**
 * Patron Visitante para recorrer el AST con logica.
 *
 * Lo usan el analisis semantico (T = Tipo) y el traductor a PigLatin
 * (T = String). La grafica del AST NO lo usa: le basta con getEtiqueta() y
 * getHijos() de Nodo.
 *
 * Al ser una interfaz, agregar un nodo nuevo obliga al compilador a marcar
 * todos los visitantes que faltan por actualizar.
 */
public interface Visitante<T> {

    T visitarPrograma(Programa nodo);

    /* Declaraciones */
    T visitarDeclaracionVariable(DeclaracionVariable nodo);
    T visitarDeclaracionArreglo(DeclaracionArreglo nodo);
    T visitarDeclaracionStructura(DeclaracionStructura nodo);
    T visitarCampoStructura(CampoStructura nodo);
    T visitarFuncion(Funcion nodo);
    T visitarParametro(Parametro nodo);

    /* Instrucciones */
    T visitarAsignacion(Asignacion nodo);
    T visitarSi(Si nodo);
    T visitarRama(Rama nodo);
    T visitarDum(Dum nodo);
    T visitarFacere(Facere nodo);
    T visitarPer(Per nodo);
    T visitarControlCiclo(ControlCiclo nodo);
    T visitarReddere(Reddere nodo);
    T visitarImprimir(Imprimir nodo);
    T visitarLeer(Leer nodo);

    /* Expresiones */
    T visitarLiteral(Literal nodo);
    T visitarOperacionBinaria(OperacionBinaria nodo);
    T visitarOperacionUnaria(OperacionUnaria nodo);
    T visitarAcceso(Acceso nodo);
    T visitarSufijoAtributo(SufijoAtributo nodo);
    T visitarSufijoIndice(SufijoIndice nodo);
    T visitarIncrementoDecremento(IncrementoDecremento nodo);
    T visitarLlamadaFuncion(LlamadaFuncion nodo);
    T visitarLiteralStructura(LiteralStructura nodo);
    T visitarAsignacionCampo(AsignacionCampo nodo);
    T visitarReservaArreglo(ReservaArreglo nodo);
}
