package com.usac.codexlatinus.ast.declaraciones;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.ast.Tipo;
import com.usac.codexlatinus.ast.Visitante;
import com.usac.codexlatinus.ast.instrucciones.Instruccion;

import java.util.List;

/**
 * actio nombre(params) { ... } finis;          -- sin retorno (tipoRetorno = VACIO)
 * ratio tipo nombre(params) { ... } finis;     -- con retorno
 *
 * Las declaraciones locales van aparte del cuerpo porque solo pueden aparecer
 * en el bloque VARIABILES[ ], al inicio. Tenerlas separadas hace que la
 * validacion "no se declara dentro de estructuras de control" salga sola.
 */
public class Funcion extends Nodo {

    private final String nombre;
    private final Tipo tipoRetorno;
    private final List<Parametro> parametros;
    private final List<Nodo> declaracionesLocales;
    private final List<Instruccion> cuerpo;

    public Funcion(String nombre, Tipo tipoRetorno, List<Parametro> parametros,
                   List<Nodo> declaracionesLocales, List<Instruccion> cuerpo,
                   int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.tipoRetorno = tipoRetorno;
        this.parametros = parametros == null ? List.of() : parametros;
        this.declaracionesLocales = declaracionesLocales == null ? List.of() : declaracionesLocales;
        this.cuerpo = cuerpo == null ? List.of() : cuerpo;
    }

    public String getNombre()                  { return nombre; }
    public Tipo getTipoRetorno()               { return tipoRetorno; }
    public List<Parametro> getParametros()     { return parametros; }
    public List<Nodo> getDeclaracionesLocales() { return declaracionesLocales; }
    public List<Instruccion> getCuerpo()       { return cuerpo; }

    /** True si es 'actio': no devuelve nada. */
    public boolean esActio() { return tipoRetorno.getBase() == Tipo.Base.VACIO; }

    @Override
    public String getEtiqueta() {
        return (esActio() ? "actio " : "ratio " + tipoRetorno + " ") + nombre + "( )";
    }

    @Override
    public List<Nodo> getHijos() { return hijos(parametros, declaracionesLocales, cuerpo); }

    @Override
    public <T> T aceptar(Visitante<T> visitante) { return visitante.visitarFuncion(this); }
}
