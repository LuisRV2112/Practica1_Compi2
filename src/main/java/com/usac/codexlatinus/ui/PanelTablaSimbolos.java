package com.usac.codexlatinus.ui;

import com.usac.codexlatinus.simbolos.Simbolo;
import com.usac.codexlatinus.simbolos.TablaSimbolos;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

/**
 * Grafica de la tabla de simbolos que pide el enunciado.
 *
 * Muestra todos los simbolos declarados durante el analisis, incluidos los de
 * ambitos que ya se cerraron: la tabla lleva un historial justo para esto,
 * porque si no, al terminar el recorrido solo quedarian los globales.
 */
public class PanelTablaSimbolos extends JPanel {

    private final Modelo modelo = new Modelo();
    private final JTable tabla = new JTable(modelo);

    public PanelTablaSimbolos() {
        super(new BorderLayout());
        setBackground(TemaEditor.FONDO_PANEL);

        tabla.setRowHeight(22);
        tabla.setBackground(TemaEditor.FONDO_PANEL);
        tabla.setForeground(TemaEditor.TEXTO);
        tabla.setGridColor(TemaEditor.BORDE);
        tabla.setSelectionBackground(TemaEditor.SELECCION);
        tabla.setSelectionForeground(Color.WHITE);
        tabla.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        tabla.getTableHeader().setBackground(TemaEditor.BORDE);
        tabla.getTableHeader().setForeground(TemaEditor.TEXTO);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        tabla.setDefaultRenderer(Object.class, new Renderer());

        int[] anchos = {150, 110, 130, 150, 60, 70, 300};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.getViewport().setBackground(TemaEditor.FONDO_PANEL);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);
    }

    public void mostrar(TablaSimbolos tablaSimbolos) {
        modelo.reemplazar(tablaSimbolos == null ? List.of() : tablaSimbolos.getHistorial());
    }

    public void limpiar() {
        modelo.reemplazar(List.of());
    }

    /* ------------------------------------------------------------------ */

    private static class Modelo extends AbstractTableModel {

        private static final String[] COLUMNAS =
                {"Nombre", "Categoria", "Tipo", "Ambito", "Nivel", "Linea", "Detalle"};

        private final List<Simbolo> simbolos = new ArrayList<>();

        void reemplazar(List<Simbolo> nuevos) {
            simbolos.clear();
            simbolos.addAll(nuevos);
            fireTableDataChanged();
        }

        @Override public int getRowCount()             { return simbolos.size(); }
        @Override public int getColumnCount()          { return COLUMNAS.length; }
        @Override public String getColumnName(int col) { return COLUMNAS[col]; }
        @Override public boolean isCellEditable(int f, int c) { return false; }

        @Override
        public Object getValueAt(int fila, int columna) {
            Simbolo simbolo = simbolos.get(fila);
            return switch (columna) {
                case 0 -> simbolo.getNombre();
                case 1 -> simbolo.getCategoria().getDescripcion();
                case 2 -> String.valueOf(simbolo.getTipo());
                case 3 -> simbolo.getNombreAmbito();
                case 4 -> simbolo.getNivelAmbito();
                case 5 -> simbolo.getLinea();
                default -> simbolo.getDetalle();
            };
        }

        Simbolo get(int fila) {
            return simbolos.get(fila);
        }
    }

    /** Un color por categoria, para distinguir de un vistazo que es cada fila. */
    private class Renderer extends DefaultTableCellRenderer {

        private static final Color COLOR_FUNCION   = new Color(0xDCDCAA);
        private static final Color COLOR_STRUCTURA = new Color(0x4EC9B0);
        private static final Color COLOR_PARAMETRO = new Color(0xC586C0);
        private static final Color COLOR_ARREGLO   = new Color(0x9CDCFE);
        private static final Color COLOR_VARIABLE  = new Color(0xD4D4D4);

        @Override
        public Component getTableCellRendererComponent(JTable tabla, Object valor,
                                                       boolean seleccionado, boolean enfocado,
                                                       int fila, int columna) {
            Component componente = super.getTableCellRendererComponent(
                    tabla, valor, seleccionado, enfocado, fila, columna);

            if (!seleccionado) {
                componente.setBackground(TemaEditor.FONDO_PANEL);
                componente.setForeground(switch (modelo.get(fila).getCategoria()) {
                    case FUNCION   -> COLOR_FUNCION;
                    case STRUCTURA -> COLOR_STRUCTURA;
                    case PARAMETRO -> COLOR_PARAMETRO;
                    case ARREGLO   -> COLOR_ARREGLO;
                    case VARIABLE  -> COLOR_VARIABLE;
                });
            }
            return componente;
        }
    }
}
