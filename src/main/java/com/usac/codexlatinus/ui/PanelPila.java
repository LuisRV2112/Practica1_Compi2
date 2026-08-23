package com.usac.codexlatinus.ui;

import com.usac.codexlatinus.pila.EstadoPila;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Grafica de la pila de procesos que pide el enunciado.
 *
 * A la izquierda se dibuja la pila (el tope arriba) y a la derecha el log de
 * operaciones que llevaron hasta el estado actual. Los botones y el deslizador
 * permiten avanzar y retroceder paso a paso.
 */
public class PanelPila extends JPanel {

    private List<EstadoPila> estados = List.of();
    private int indice = 0;

    private final DibujoPila dibujo = new DibujoPila();
    private final JTextArea log = new JTextArea();
    private final JLabel contador = new JLabel("0 / 0");
    private final JLabel descripcion = new JLabel(" ");
    private final JSlider deslizador = new JSlider(0, 0, 0);

    private final JButton botonInicio = new JButton("|<");
    private final JButton botonAtras = new JButton("< Atras");
    private final JButton botonSiguiente = new JButton("Siguiente >");
    private final JButton botonFinal = new JButton(">|");

    public PanelPila() {
        super(new BorderLayout());
        setBackground(TemaEditor.FONDO_PANEL);

        add(construirControles(), BorderLayout.NORTH);

        log.setEditable(false);
        log.setBackground(new Color(0x101010));
        log.setForeground(new Color(0xD4D4D4));
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JScrollPane scrollLog = new JScrollPane(log);
        scrollLog.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(TemaEditor.BORDE), "LOG"));
        scrollLog.getViewport().setBackground(new Color(0x101010));

        JScrollPane scrollPila = new JScrollPane(dibujo);
        scrollPila.setBorder(null);
        scrollPila.getViewport().setBackground(TemaEditor.FONDO_PANEL);

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrollPila, scrollLog);
        division.setResizeWeight(0.45);
        division.setBorder(null);
        add(division, BorderLayout.CENTER);

        actualizar();
    }

    private JPanel construirControles() {
        botonInicio.addActionListener(e -> irA(0));
        botonAtras.addActionListener(e -> irA(indice - 1));
        botonSiguiente.addActionListener(e -> irA(indice + 1));
        botonFinal.addActionListener(e -> irA(estados.size() - 1));

        deslizador.addChangeListener(e -> {
            if (deslizador.getValueIsAdjusting() || deslizador.getValue() != indice) {
                irA(deslizador.getValue());
            }
        });
        deslizador.setBackground(TemaEditor.FONDO_PANEL);

        contador.setForeground(TemaEditor.TEXTO);
        contador.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        descripcion.setForeground(new Color(0x9CDCFE));
        descripcion.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        botones.setBackground(TemaEditor.FONDO_PANEL);
        for (JButton boton : new JButton[]{botonInicio, botonAtras, botonSiguiente, botonFinal}) {
            boton.setFocusable(false);
            botones.add(boton);
        }
        botones.add(contador);

        JPanel superior = new JPanel(new BorderLayout());
        superior.setBackground(TemaEditor.FONDO_PANEL);
        superior.add(botones, BorderLayout.WEST);
        superior.add(deslizador, BorderLayout.CENTER);

        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setBackground(TemaEditor.FONDO_PANEL);
        contenedor.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        contenedor.add(superior, BorderLayout.NORTH);
        contenedor.add(descripcion, BorderLayout.SOUTH);
        return contenedor;
    }

    /* ------------------------------------------------------------------ */

    public void mostrar(List<EstadoPila> nuevos) {
        this.estados = nuevos == null ? List.of() : nuevos;
        this.indice = 0;
        deslizador.setMinimum(0);
        deslizador.setMaximum(Math.max(0, estados.size() - 1));
        deslizador.setValue(0);
        actualizar();
    }

    public void limpiar() {
        mostrar(List.of());
    }

    private void irA(int nuevoIndice) {
        if (estados.isEmpty()) {
            return;
        }
        indice = Math.max(0, Math.min(nuevoIndice, estados.size() - 1));
        if (deslizador.getValue() != indice) {
            deslizador.setValue(indice);
        }
        actualizar();
    }

    private void actualizar() {
        boolean hay = !estados.isEmpty();
        botonInicio.setEnabled(hay && indice > 0);
        botonAtras.setEnabled(hay && indice > 0);
        botonSiguiente.setEnabled(hay && indice < estados.size() - 1);
        botonFinal.setEnabled(hay && indice < estados.size() - 1);

        if (!hay) {
            contador.setText("0 / 0");
            descripcion.setText("Analiza un codigo para ver la pila de procesos.");
            log.setText("");
            dibujo.setPila(List.of());
            return;
        }

        EstadoPila estado = estados.get(indice);
        contador.setText((indice + 1) + " / " + estados.size());
        descripcion.setText("Paso " + estado.getNumero() + ":  " + estado.getTextoLog()
                + (estado.getLinea() > 0 ? "   (linea " + estado.getLinea() + ")" : ""));

        // El log muestra las operaciones hasta el estado actual, no todas.
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i <= indice; i++) {
            texto.append(estados.get(i).getTextoLog()).append('\n');
        }
        log.setText(texto.toString());
        log.setCaretPosition(log.getDocument().getLength());

        dibujo.setPila(estado.getPila());
    }

    /* ==================== DIBUJO DE LA PILA ========================== */

    /**
     * Dibuja la pila como cajas apiladas, con el tope arriba.
     * Los simbolos terminales y las reglas se pintan distinto para que se vea
     * como se van reemplazando unos por otros.
     */
    private static class DibujoPila extends JPanel {

        private static final int ANCHO_CAJA = 190;
        private static final int ALTO_CAJA = 34;
        private static final int SEPARACION = 6;
        private static final int MARGEN = 20;

        private static final Color FONDO_CONTENEDOR = new Color(0xFAF0C8);
        private static final Color CAJA_REGLA       = new Color(0xBFD9F2);
        private static final Color CAJA_TERMINAL    = new Color(0xF5C6CB);
        private static final Color BORDE_CAJA       = new Color(0x555555);
        private static final Color TEXTO_CAJA       = new Color(0x1E1E1E);

        private List<String> pila = List.of();

        DibujoPila() {
            setBackground(TemaEditor.FONDO_PANEL);
        }

        void setPila(List<String> pila) {
            this.pila = pila;
            int alto = MARGEN * 2 + Math.max(6, pila.size()) * (ALTO_CAJA + SEPARACION);
            setPreferredSize(new Dimension(ANCHO_CAJA + MARGEN * 2 + 40, alto));
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graficos) {
            super.paintComponent(graficos);
            Graphics2D g = (Graphics2D) graficos;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int alturaContenedor = Math.max(6, pila.size()) * (ALTO_CAJA + SEPARACION) + SEPARACION;
            int x = MARGEN;
            int y = MARGEN;

            // Contenedor de la pila.
            g.setColor(FONDO_CONTENEDOR);
            g.fillRoundRect(x - 8, y - 8, ANCHO_CAJA + 16, alturaContenedor + 16, 12, 12);

            if (pila.isEmpty()) {
                g.setColor(TEXTO_CAJA);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
                dibujarCentrado(g, "Pila vacia", x, y + alturaContenedor / 2 - ALTO_CAJA / 2);
                return;
            }

            // El tope de la pila es el ultimo elemento, y va arriba.
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            for (int i = pila.size() - 1; i >= 0; i--) {
                String simbolo = pila.get(i);
                int posY = y + (pila.size() - 1 - i) * (ALTO_CAJA + SEPARACION);

                g.setColor(esRegla(simbolo) ? CAJA_REGLA : CAJA_TERMINAL);
                g.fillRoundRect(x, posY, ANCHO_CAJA, ALTO_CAJA, 10, 10);
                g.setColor(BORDE_CAJA);
                g.drawRoundRect(x, posY, ANCHO_CAJA, ALTO_CAJA, 10, 10);

                g.setColor(TEXTO_CAJA);
                dibujarCentrado(g, recortar(g, simbolo), x, posY);
            }
        }

        private void dibujarCentrado(Graphics2D g, String texto, int x, int y) {
            FontMetrics metricas = g.getFontMetrics();
            int ancho = metricas.stringWidth(texto);
            g.drawString(texto,
                    x + (ANCHO_CAJA - ancho) / 2,
                    y + (ALTO_CAJA + metricas.getAscent()) / 2 - 2);
        }

        /** Corta con puntos suspensivos lo que no cabe en la caja. */
        private String recortar(Graphics2D g, String texto) {
            FontMetrics metricas = g.getFontMetrics();
            if (metricas.stringWidth(texto) <= ANCHO_CAJA - 12) {
                return texto;
            }
            StringBuilder corto = new StringBuilder();
            for (char caracter : texto.toCharArray()) {
                if (metricas.stringWidth(corto.toString() + caracter + "...") > ANCHO_CAJA - 12) {
                    break;
                }
                corto.append(caracter);
            }
            return corto + "...";
        }

        /**
         * Las reglas de la gramatica van en minuscula y sin simbolos raros;
         * los terminales son el texto literal del token.
         */
        private boolean esRegla(String simbolo) {
            if (simbolo.isEmpty()) {
                return false;
            }
            for (char caracter : simbolo.toCharArray()) {
                if (!Character.isLetterOrDigit(caracter)) {
                    return false;
                }
            }
            return Character.isLowerCase(simbolo.charAt(0));
        }
    }
}
