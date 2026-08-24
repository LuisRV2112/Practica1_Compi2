package com.usac.codexlatinus.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.function.BiConsumer;

/**
 * Iconos de la barra de herramientas, dibujados con Java2D.
 *
 * Se generan por codigo en vez de cargarse desde archivos PNG por tres razones:
 * no hay que empaquetar recursos en el jar, se ven nitidos en cualquier
 * resolucion, y el color se ajusta al tema sin tener que reexportar imagenes.
 */
public final class IconosCodex {

    private static final int TAMANIO = 16;

    public static final Color AZUL     = new Color(0x569CD6);
    public static final Color VERDE    = new Color(0x4EC9B0);
    public static final Color AMARILLO = new Color(0xDCDCAA);
    public static final Color MAGENTA  = new Color(0xC586C0);
    public static final Color GRIS     = new Color(0xB0B0B0);

    private IconosCodex() {
    }

    /* ======================= ICONOS PUBLICOS ========================= */

    /** Hoja en blanco: nuevo archivo. */
    public static Icon nuevo() {
        return dibujo(GRIS, (g, color) -> {
            g.draw(new Path2D.Double() {{
                moveTo(3, 1.5); lineTo(9.5, 1.5); lineTo(13, 5); lineTo(13, 14.5);
                lineTo(3, 14.5); closePath();
            }});
            g.draw(new Path2D.Double() {{
                moveTo(9.5, 1.5); lineTo(9.5, 5); lineTo(13, 5);
            }});
        });
    }

    /** Carpeta: abrir archivo. */
    public static Icon abrir() {
        return dibujo(AMARILLO, (g, color) -> {
            g.draw(new Path2D.Double() {{
                moveTo(1.5, 12.5); lineTo(1.5, 3.5); lineTo(6, 3.5); lineTo(7.5, 5.5);
                lineTo(14.5, 5.5); lineTo(14.5, 12.5); closePath();
            }});
        });
    }

    /** Diskette: guardar. */
    public static Icon guardar() {
        return dibujo(AZUL, (g, color) -> {
            g.draw(new Path2D.Double() {{
                moveTo(2.5, 2.5); lineTo(11.5, 2.5); lineTo(13.5, 4.5);
                lineTo(13.5, 13.5); lineTo(2.5, 13.5); closePath();
            }});
            g.draw(new Path2D.Double() {{
                moveTo(5, 2.5); lineTo(5, 6.5); lineTo(11, 6.5); lineTo(11, 2.5);
            }});
            g.draw(new Path2D.Double() {{
                moveTo(4.5, 13.5); lineTo(4.5, 9.5); lineTo(11.5, 9.5); lineTo(11.5, 13.5);
            }});
        });
    }

    /** Triangulo de reproduccion: analizar. */
    public static Icon analizar() {
        return dibujo(VERDE, (g, color) -> {
            Path2D.Double triangulo = new Path2D.Double();
            triangulo.moveTo(4, 2.5);
            triangulo.lineTo(13, 8);
            triangulo.lineTo(4, 13.5);
            triangulo.closePath();
            g.setColor(color);
            g.fill(triangulo);
        });
    }

    /** Arbol: grafica del AST. */
    public static Icon arbol() {
        return dibujo(AZUL, (g, color) -> {
            g.draw(new Path2D.Double() {{ moveTo(8, 4); lineTo(8, 6.5); }});
            g.draw(new Path2D.Double() {{ moveTo(4, 12); lineTo(4, 9.5); lineTo(12, 9.5); lineTo(12, 12); }});
            g.draw(new Path2D.Double() {{ moveTo(8, 6.5); lineTo(8, 9.5); }});
            g.setColor(color);
            g.fillRect(6, 1, 4, 3);
            g.fillRect(2, 12, 4, 3);
            g.fillRect(10, 12, 4, 3);
        });
    }

    /** Flechas cruzadas: traduccion. */
    public static Icon traducir() {
        return dibujo(MAGENTA, (g, color) -> {
            g.draw(new Path2D.Double() {{
                moveTo(2, 5); lineTo(11, 5); moveTo(8.5, 2.5); lineTo(11, 5); lineTo(8.5, 7.5);
            }});
            g.draw(new Path2D.Double() {{
                moveTo(14, 11); lineTo(5, 11); moveTo(7.5, 8.5); lineTo(5, 11); lineTo(7.5, 13.5);
            }});
        });
    }

    /** Cajas apiladas: pila de procesos. */
    public static Icon pila() {
        return dibujo(AMARILLO, (g, color) -> {
            g.drawRect(3, 2, 10, 3);
            g.drawRect(3, 6, 10, 3);
            g.drawRect(3, 10, 10, 3);
        });
    }

    /* ========================= INFRAESTRUCTURA ======================= */

    /**
     * Crea un icono a partir de una rutina de dibujo.
     * El trazo y el suavizado se configuran una sola vez aqui.
     */
    private static Icon dibujo(Color color, BiConsumer<Graphics2D, Color> rutina) {
        return new Icon() {
            @Override
            public void paintIcon(Component componente, Graphics graficos, int x, int y) {
                Graphics2D g = (Graphics2D) graficos.create();
                g.translate(x, y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(color);
                rutina.accept(g, color);
                g.dispose();
            }

            @Override public int getIconWidth()  { return TAMANIO; }
            @Override public int getIconHeight() { return TAMANIO; }
        };
    }
}
