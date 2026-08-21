package com.usac.codexlatinus.errores;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Coleccion central de errores. Todas las fases del compilador
 * (lexica, sintactica y semantica) reportan aqui.
 */
public class ListaErrores {

    private final List<ErrorCompilacion> errores = new ArrayList<>();

    public void agregar(ErrorCompilacion error) {
        errores.add(error);
    }

    public void agregar(TipoError tipo, String lexema, String descripcion, int linea, int columna) {
        errores.add(new ErrorCompilacion(tipo, lexema, descripcion, linea, columna));
    }

    /** Atajo para reportar errores desde el analizador semantico. */
    public void semantico(String lexema, String descripcion, int linea, int columna) {
        agregar(TipoError.SEMANTICO, lexema, descripcion, linea, columna);
    }

    public List<ErrorCompilacion> getErrores() {
        return errores;
    }

    public List<ErrorCompilacion> getPorTipo(TipoError tipo) {
        return errores.stream().filter(e -> e.getTipo() == tipo).toList();
    }

    public boolean hayErrores() {
        return !errores.isEmpty();
    }

    /** True si el codigo es sintacticamente valido (aun podria tener errores semanticos). */
    public boolean parseoExitoso() {
        return errores.stream()
                .noneMatch(e -> e.getTipo() == TipoError.LEXICO || e.getTipo() == TipoError.SINTACTICO);
    }

    public int cantidad() {
        return errores.size();
    }

    public void limpiar() {
        errores.clear();
    }

    /** Ordena por linea y columna para presentarlos en la tabla de la interfaz. */
    public void ordenar() {
        errores.sort(Comparator
                .comparingInt(ErrorCompilacion::getLinea)
                .thenComparingInt(ErrorCompilacion::getColumna));
    }
}
