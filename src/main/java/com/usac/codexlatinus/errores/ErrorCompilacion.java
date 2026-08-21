package com.usac.codexlatinus.errores;

/**
 * Representa un error individual detectado durante la compilacion.
 * Se usa tanto para la tabla de errores de la interfaz como para el reporte HTML.
 */
public class ErrorCompilacion {

    private final TipoError tipo;
    private final String lexema;
    private final String descripcion;
    private final int linea;
    private final int columna;

    public ErrorCompilacion(TipoError tipo, String lexema, String descripcion, int linea, int columna) {
        this.tipo = tipo;
        this.lexema = lexema == null ? "" : lexema;
        this.descripcion = descripcion;
        this.linea = linea;
        this.columna = columna;
    }

    public TipoError getTipo()      { return tipo; }
    public String getLexema()       { return lexema; }
    public String getDescripcion()  { return descripcion; }
    public int getLinea()           { return linea; }
    public int getColumna()         { return columna; }

    @Override
    public String toString() {
        return String.format("[%s] Linea %d, Columna %d -> %s  (lexema: '%s')",
                tipo.getDescripcion(), linea, columna, descripcion, lexema);
    }
}
