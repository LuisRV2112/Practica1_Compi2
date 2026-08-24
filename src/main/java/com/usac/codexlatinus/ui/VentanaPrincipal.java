package com.usac.codexlatinus.ui;

import com.usac.codexlatinus.Compilador;
import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.grafico.GeneradorDot;

import org.fife.ui.rsyntaxtextarea.AbstractTokenMakerFactory;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.TokenMakerFactory;
import org.fife.ui.rtextarea.RTextScrollPane;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;

/**
 * Ventana principal del IDE.
 *
 * Distribucion:
 *   - arriba  editor con numeros de linea y coloreado propio
 *   - abajo   pestañas con errores, AST en texto y consola
 *   - barra de estado con la posicion del cursor y el resultado del analisis
 */
public class VentanaPrincipal extends JFrame {

    /** Tipo MIME propio con el que se registra nuestro coloreador. */
    private static final String SINTAXIS_CODEX = "text/codexlatinus";

    private static final String PLANTILLA_NUEVA = """
            VARIABILES>
            esto comandante : textum "Estudiante X";

            MAIOR>
            >> "Hola comandante!";

            FINIS;
            """;

    private final Compilador compilador = new Compilador();
    private final GestorArchivos archivos = new GestorArchivos();

    private RSyntaxTextArea editor;
    private PanelErrores panelErrores;
    private PanelTablaSimbolos panelSimbolos;
    private PanelPila panelPila;
    private JTextArea areaAst;
    private RSyntaxTextArea areaPigLatin;
    private JTextArea consola;
    private JTabbedPane pestañas;
    private ParserErrores parserErrores;
    private JLabel indicadorEstado;
    private JLabel estadoPosicion;
    private JLabel estadoResultado;

    public VentanaPrincipal() {
        super("Codex Latinus");
        registrarColoreador();
        construirInterfaz();
        configurarVentana();
        nuevoArchivo();
    }

    /* ===================== CONSTRUCCION DE LA UI ====================== */

    /**
     * Registra ColoreadorCodex como el resaltador del tipo MIME propio.
     * Esto es lo que hace que el coloreado salga de nuestro lexer y no de un
     * lenguaje predefinido de la libreria.
     */
    private void registrarColoreador() {
        AbstractTokenMakerFactory fabrica =
                (AbstractTokenMakerFactory) TokenMakerFactory.getDefaultInstance();
        fabrica.putMapping(SINTAXIS_CODEX, ColoreadorCodex.class.getName());
    }

    private void construirInterfaz() {
        setJMenuBar(construirMenu());

        editor = new RSyntaxTextArea(28, 100);
        editor.setSyntaxEditingStyle(SINTAXIS_CODEX);
        editor.setCodeFoldingEnabled(false);
        TemaEditor.aplicar(editor);

        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { marcarCambio(); }
            @Override public void removeUpdate(DocumentEvent e)  { marcarCambio(); }
            @Override public void changedUpdate(DocumentEvent e) { }
        });
        editor.addCaretListener(e -> actualizarPosicion());

        // Subrayado ondulado de errores sobre el propio codigo, con tooltip.
        parserErrores = new ParserErrores();
        editor.addParser(parserErrores);
        editor.setParserDelay(200);
        ToolTipManager.sharedInstance().registerComponent(editor);

        // Ctrl + rueda del raton cambia el tamaño de letra, como en cualquier editor.
        editor.addMouseWheelListener(evento -> {
            if ((evento.getModifiersEx() & java.awt.event.InputEvent.CTRL_DOWN_MASK) == 0) {
                editor.getParent().dispatchEvent(evento);
                return;
            }
            Font actual = editor.getFont();
            int tamanio = actual.getSize() - evento.getWheelRotation();
            tamanio = Math.max(9, Math.min(32, tamanio));
            editor.setFont(actual.deriveFont((float) tamanio));
        });

        RTextScrollPane scrollEditor = new RTextScrollPane(editor);
        scrollEditor.setLineNumbersEnabled(true);
        scrollEditor.setBorder(null);
        TemaEditor.aplicarAlMargen(scrollEditor.getGutter());

        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                scrollEditor, construirPanelInferior());
        division.setResizeWeight(0.68);
        division.setBorder(null);
        division.setDividerSize(6);

        setLayout(new BorderLayout());
        add(construirBarraHerramientas(), BorderLayout.NORTH);
        add(division, BorderLayout.CENTER);
        add(construirBarraEstado(), BorderLayout.SOUTH);
    }

    private JPanel construirPanelInferior() {
        panelErrores = new PanelErrores();
        panelErrores.setAlSeleccionarLinea(this::irALinea);

        panelSimbolos = new PanelTablaSimbolos();
        panelPila = new PanelPila();
        areaAst = crearAreaTexto();

        // La traduccion se muestra con el mismo coloreado: los simbolos y los
        // literales no cambian, asi que sigue siendo legible.
        areaPigLatin = new RSyntaxTextArea();
        areaPigLatin.setSyntaxEditingStyle(SINTAXIS_CODEX);
        areaPigLatin.setEditable(false);
        areaPigLatin.setCodeFoldingEnabled(false);
        TemaEditor.aplicar(areaPigLatin);
        consola = crearAreaTexto();

        pestañas = new JTabbedPane();
        pestañas.setBackground(TemaEditor.FONDO_PANEL);
        pestañas.setForeground(TemaEditor.TEXTO);
        pestañas.addTab("Errores", panelErrores);
        pestañas.addTab("Tabla de simbolos", panelSimbolos);
        pestañas.addTab("AST", envolver(areaAst));
        pestañas.addTab("PigLatin", envolver(areaPigLatin));
        pestañas.addTab("Pila de procesos", panelPila);
        pestañas.addTab("Consola", envolver(consola));

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(TemaEditor.FONDO_PANEL);
        panel.add(pestañas, BorderLayout.CENTER);
        return panel;
    }

    private JTextArea crearAreaTexto() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setBackground(TemaEditor.FONDO_PANEL);
        area.setForeground(TemaEditor.TEXTO);
        area.setCaretColor(TemaEditor.CURSOR);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        return area;
    }

    private JScrollPane envolver(Component componente) {
        JScrollPane scroll = new JScrollPane(componente);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(TemaEditor.FONDO_PANEL);
        return scroll;
    }

    private JMenuBar construirMenu() {
        JMenuBar barra = new JMenuBar();

        JMenu menuArchivo = new JMenu("Archivo");
        menuArchivo.setMnemonic(KeyEvent.VK_A);
        menuArchivo.add(item("Nuevo", KeyEvent.VK_N, this::nuevoArchivo));
        menuArchivo.add(item("Abrir...", KeyEvent.VK_O, this::abrirArchivo));
        menuArchivo.addSeparator();
        menuArchivo.add(item("Guardar", KeyEvent.VK_S, this::guardarArchivo));
        menuArchivo.add(item("Guardar como...", 0, this::guardarArchivoComo));
        menuArchivo.addSeparator();
        menuArchivo.add(item("Exportar a PigLatin (.pig)", 0, this::exportarPigLatin));
        menuArchivo.addSeparator();
        menuArchivo.add(item("Salir", 0, this::salir));

        JMenu menuAnalizar = new JMenu("Analizar");
        menuAnalizar.setMnemonic(KeyEvent.VK_N);
        JMenuItem analizar = new JMenuItem("Analizar");
        analizar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
        analizar.addActionListener(e -> analizar());
        menuAnalizar.add(analizar);
        menuAnalizar.add(item("Ver grafica del AST (PNG)", 0, this::verGraficaAst));
        menuAnalizar.add(item("Ver grafica del AST (SVG)", 0, this::verGraficaAstSvg));
        menuAnalizar.add(item("Ver traduccion a PigLatin", 0, this::verPigLatin));

        JMenu menuAyuda = new JMenu("Ayuda");
        menuAyuda.add(item("Acerca de", 0, this::acercaDe));

        barra.add(menuArchivo);
        barra.add(menuAnalizar);
        barra.add(menuAyuda);
        return barra;
    }

    private JMenuItem item(String texto, int teclaRapida, Runnable accion) {
        JMenuItem elemento = new JMenuItem(texto);
        if (teclaRapida != 0) {
            elemento.setAccelerator(KeyStroke.getKeyStroke(teclaRapida,
                    Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        }
        elemento.addActionListener(e -> accion.run());
        return elemento;
    }

    private JToolBar construirBarraHerramientas() {
        JToolBar barra = new JToolBar();
        barra.setFloatable(false);
        barra.setBackground(TemaEditor.FONDO_PANEL);
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, TemaEditor.BORDE),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));

        barra.add(boton("Nuevo", IconosCodex.nuevo(),
                "Empezar un archivo nuevo (Ctrl+N)", this::nuevoArchivo));
        barra.add(boton("Abrir", IconosCodex.abrir(),
                "Abrir un archivo .lat (Ctrl+O)", this::abrirArchivo));
        barra.add(boton("Guardar", IconosCodex.guardar(),
                "Guardar el archivo actual (Ctrl+S)", this::guardarArchivo));

        barra.addSeparator(new Dimension(14, 0));

        barra.add(boton("Analizar", IconosCodex.analizar(),
                "Analizar el codigo (F5)", this::analizar));

        barra.addSeparator(new Dimension(14, 0));

        barra.add(boton("AST", IconosCodex.arbol(),
                "Ver la grafica del AST como imagen PNG", this::verGraficaAst));
        barra.add(boton("AST SVG", IconosCodex.arbol(),
                "Ver la grafica del AST en el navegador; util para arboles grandes",
                this::verGraficaAstSvg));
        barra.add(boton("PigLatin", IconosCodex.traducir(),
                "Ver la traduccion a PigLatin", this::verPigLatin));

        return barra;
    }

    private JButton boton(String texto, Icon icono, String ayuda, Runnable accion) {
        JButton elemento = new JButton(texto, icono);
        elemento.setToolTipText(ayuda);
        elemento.setFocusable(false);
        elemento.setIconTextGap(6);
        elemento.setMargin(new Insets(5, 10, 5, 10));
        elemento.addActionListener(e -> accion.run());
        return elemento;
    }

    private JPanel construirBarraEstado() {
        // Circulo de color a la izquierda: verde correcto, rojo con errores.
        indicadorEstado = new JLabel("\u25CF");
        indicadorEstado.setForeground(TemaEditor.BORDE);
        indicadorEstado.setFont(indicadorEstado.getFont().deriveFont(14f));

        estadoPosicion = new JLabel("Linea 1, Columna 1");
        estadoResultado = new JLabel("Listo");
        estadoPosicion.setForeground(new Color(0x909090));
        estadoResultado.setForeground(TemaEditor.TEXTO);
        estadoPosicion.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JPanel izquierda = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        izquierda.setBackground(TemaEditor.FONDO_PANEL);
        izquierda.add(indicadorEstado);
        izquierda.add(estadoResultado);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(TemaEditor.FONDO_PANEL);
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, TemaEditor.BORDE),
                BorderFactory.createEmptyBorder(4, 10, 4, 12)));
        barra.add(izquierda, BorderLayout.WEST);
        barra.add(estadoPosicion, BorderLayout.EAST);
        return barra;
    }

    /** Pone el texto y el color del indicador de la barra de estado. */
    private void ponerEstado(String texto, Color color) {
        estadoResultado.setText(texto);
        estadoResultado.setForeground(color);
        indicadorEstado.setForeground(color);
    }

    /**
     * Muestra la cantidad de resultados en el titulo de cada pestaña, para no
     * tener que abrirlas una por una para saber si hay algo adentro.
     */
    private void actualizarTitulosPestanias(int errores, int simbolos, int pasos) {
        pestañas.setTitleAt(0, errores > 0 ? "Errores (" + errores + ")" : "Errores");
        pestañas.setTitleAt(1, simbolos > 0
                ? "Tabla de simbolos (" + simbolos + ")" : "Tabla de simbolos");
        pestañas.setTitleAt(4, pasos > 0 ? "Pila de procesos (" + pasos + ")" : "Pila de procesos");
    }

    private void configurarVentana() {
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                salir();
            }
        });
        setSize(1280, 820);
        setLocationRelativeTo(null);
    }

    /* ========================== ACCIONES ============================== */

    private void nuevoArchivo() {
        if (!archivos.confirmarDescartarCambios(this, editor.getText())) {
            return;
        }
        archivos.nuevo();
        editor.setText(PLANTILLA_NUEVA);
        editor.setCaretPosition(0);
        limpiarResultados();
        archivos.nuevo();   // setText disparo el listener de cambios
        actualizarTitulo();
    }

    private void abrirArchivo() {
        if (!archivos.confirmarDescartarCambios(this, editor.getText())) {
            return;
        }
        String contenido = archivos.abrir(this);
        if (contenido == null) {
            return;
        }
        Path ruta = archivos.getArchivoActual();
        editor.setText(contenido);
        editor.setCaretPosition(0);
        limpiarResultados();

        // setText marco el documento como modificado; se restaura el estado real.
        archivos.nuevo();
        reabrirSilencioso(ruta);
        actualizarTitulo();
        imprimirEnConsola("Archivo abierto: " + ruta);
    }

    /** Restaura la ruta tras el setText, sin volver a leer del disco. */
    private void reabrirSilencioso(Path ruta) {
        try {
            var campo = GestorArchivos.class.getDeclaredField("archivoActual");
            campo.setAccessible(true);
            campo.set(archivos, ruta);
        } catch (ReflectiveOperationException e) {
            // Si falla, lo unico que se pierde es el nombre en el titulo.
        }
    }

    private void guardarArchivo() {
        if (archivos.guardar(this, editor.getText())) {
            actualizarTitulo();
            imprimirEnConsola("Guardado: " + archivos.getArchivoActual());
        }
    }

    private void guardarArchivoComo() {
        if (archivos.guardarComo(this, editor.getText())) {
            actualizarTitulo();
            imprimirEnConsola("Guardado: " + archivos.getArchivoActual());
        }
    }

    private void exportarPigLatin() {
        String traduccion = obtenerTraduccion();
        if (traduccion == null) {
            return;
        }
        if (archivos.exportarPigLatin(this, traduccion)) {
            imprimirEnConsola("Traduccion exportada a PigLatin.");
        }
    }

    /** Muestra la traduccion en su pestaña, analizando antes si hace falta. */
    private void verPigLatin() {
        String traduccion = obtenerTraduccion();
        if (traduccion == null) {
            return;
        }
        areaPigLatin.setText(traduccion);
        areaPigLatin.setCaretPosition(0);
        pestañas.setSelectedIndex(3);
    }

    /**
     * Traduce el codigo actual. Analiza primero si aun no se ha hecho, y avisa
     * si el codigo tiene errores: no tiene sentido traducir algo invalido.
     */
    private String obtenerTraduccion() {
        if (compilador.getAst() == null) {
            analizar();
        }
        if (compilador.getAst() == null || compilador.getErrores().hayErrores()) {
            JOptionPane.showMessageDialog(this,
                    "Primero hay que corregir los errores del codigo.\n"
                            + "La traduccion se genera recorriendo el AST, y el AST solo\n"
                            + "se construye cuando el analisis pasa limpio.",
                    "No se puede traducir", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return compilador.traducirAPigLatin();
    }

    private void analizar() {
        limpiarResultados();
        long inicio = System.currentTimeMillis();

        boolean exito = compilador.analizar(editor.getText());
        long duracion = System.currentTimeMillis() - inicio;

        panelErrores.mostrar(compilador.getErrores());
        panelSimbolos.mostrar(compilador.getTablaSimbolos());
        panelPila.mostrar(compilador.getEstadosPila());

        // Subraya los errores sobre el propio codigo.
        parserErrores.setErrores(compilador.getErrores());
        editor.forceReparsing(parserErrores);

        int cantidadErrores = compilador.getErrores().cantidad();
        int cantidadSimbolos = compilador.getTablaSimbolos() == null
                ? 0 : compilador.getTablaSimbolos().getHistorial().size();
        actualizarTitulosPestanias(cantidadErrores, cantidadSimbolos,
                compilador.getEstadosPila().size());

        if (exito) {
            ponerEstado("Analisis correcto  -  0 errores  (" + duracion + " ms)",
                    new Color(0x4EC9B0));
            areaAst.setText(arbolComoTexto(compilador.getAst()));
            areaAst.setCaretPosition(0);
            areaPigLatin.setText(compilador.traducirAPigLatin());
            areaPigLatin.setCaretPosition(0);
            pestañas.setSelectedIndex(1);   // pestaña de la tabla de simbolos
            imprimirEnConsola("Analisis correcto en " + duracion + " ms.");
        } else {
            ponerEstado("Analisis con " + cantidadErrores + " error(es)  -  "
                    + "doble clic en la tabla para ir a la linea", new Color(0xF44747));
            areaAst.setText("No se genero AST porque el codigo tiene errores.");
            pestañas.setSelectedIndex(0);   // pestaña de errores
            imprimirEnConsola("Se encontraron " + cantidadErrores + " error(es).");
        }
    }

    private void verGraficaAst() {
        generarGraficaAst(GeneradorDot.Formato.PNG);
    }

    private void verGraficaAstSvg() {
        generarGraficaAst(GeneradorDot.Formato.SVG);
    }

    /**
     * Genera la grafica del AST en el formato pedido.
     *
     * El PNG se muestra dentro de la aplicacion. El SVG se abre en el navegador
     * porque Swing no sabe dibujar SVG sin una libreria extra, y ademas el
     * navegador da zoom y busqueda de texto, que es justo lo que hace falta
     * cuando el arbol es grande.
     */
    private void generarGraficaAst(GeneradorDot.Formato formato) {
        if (compilador.getAst() == null) {
            analizar();
        }
        if (compilador.getAst() == null) {
            JOptionPane.showMessageDialog(this,
                    "Primero hay que analizar un codigo sin errores.",
                    "Sin AST", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Path carpeta = Path.of("reportes");
            Path imagen = new GeneradorDot()
                    .generarImagen(compilador.getAst(), carpeta, "ast", formato);

            if (imagen == null) {
                JOptionPane.showMessageDialog(this,
                        "No se encontro Graphviz, asi que solo se genero el archivo DOT:\n"
                                + "reportes/ast.dot\n\n"
                                + "Para generar la imagen:  sudo dnf install graphviz",
                        "Graphviz no disponible", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (formato == GeneradorDot.Formato.SVG) {
                abrirEnElSistema(imagen);
            } else {
                mostrarImagen(imagen, "Grafica del AST");
            }
            imprimirEnConsola("Grafica generada: " + imagen.toAbsolutePath());

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo generar la grafica:\n" + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Abre un archivo con la aplicacion que el sistema tenga asociada.
     *
     * Se intenta primero con Desktop, que es la via estandar de Java, pero en
     * varios escritorios de Linux no esta soportada; por eso el respaldo con
     * xdg-open. Si ninguna funciona, al menos se le dice al usuario donde quedo
     * el archivo.
     */
    private void abrirEnElSistema(Path archivo) {
        Path ruta = archivo.toAbsolutePath();

        try {
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(ruta.toUri());
                return;
            }
        } catch (Exception ignorada) {
            // Se intenta con el respaldo.
        }

        try {
            new ProcessBuilder("xdg-open", ruta.toString()).start();
            return;
        } catch (Exception ignorada) {
            // Ninguna via funciono.
        }

        JOptionPane.showMessageDialog(this,
                "El archivo se genero pero no se pudo abrir automaticamente.\n"
                        + "Abrelo con tu navegador:\n\n" + ruta,
                "Archivo generado", JOptionPane.INFORMATION_MESSAGE);
    }

    private void mostrarImagen(Path imagen, String titulo) {
        JLabel etiqueta = new JLabel(new ImageIcon(imagen.toAbsolutePath().toString()));
        JScrollPane scroll = new JScrollPane(etiqueta);
        scroll.getViewport().setBackground(TemaEditor.FONDO);

        JDialog ventana = new JDialog(this, titulo, false);
        ventana.add(scroll);
        ventana.setSize(1100, 720);
        ventana.setLocationRelativeTo(this);
        ventana.setVisible(true);
    }

    private void salir() {
        if (archivos.confirmarDescartarCambios(this, editor.getText())) {
            dispose();
            System.exit(0);
        }
    }

    private void acercaDe() {
        JOptionPane.showMessageDialog(this,
                """
                Codex Latinus
                Practica 1 - Organizacion de Lenguajes y Compiladores 2
                Universidad de San Carlos de Guatemala
                Centro Universitario de Occidente

                Java + ANTLR4 + RSyntaxTextArea + Graphviz
                """,
                "Acerca de", JOptionPane.INFORMATION_MESSAGE);
    }

    /* ========================== AUXILIARES ============================ */

    private void marcarCambio() {
        archivos.marcarModificado();
        actualizarTitulo();
    }

    private void actualizarTitulo() {
        setTitle("Codex Latinus  -  " + archivos.getNombreParaTitulo());
    }

    private void actualizarPosicion() {
        int linea = editor.getCaretLineNumber() + 1;
        int columna = editor.getCaretOffsetFromLineStart() + 1;
        estadoPosicion.setText("Linea " + linea + ", Columna " + columna);
    }

    private void irALinea(int linea) {
        try {
            int inicio = editor.getLineStartOffset(Math.max(0, linea - 1));
            editor.setCaretPosition(inicio);
            editor.requestFocusInWindow();
        } catch (Exception e) {
            // Linea fuera de rango: no hay nada que hacer.
        }
    }

    private void limpiarResultados() {
        panelErrores.limpiar();
        panelSimbolos.limpiar();
        panelPila.limpiar();
        areaAst.setText("");
        areaPigLatin.setText("");
        ponerEstado("Listo", TemaEditor.TEXTO);
        actualizarTitulosPestanias(0, 0, 0);

        if (parserErrores != null) {
            parserErrores.limpiar();
            editor.forceReparsing(parserErrores);
        }
    }

    private void imprimirEnConsola(String mensaje) {
        consola.append(mensaje + "\n");
        consola.setCaretPosition(consola.getDocument().getLength());
    }

    /** Dibuja el AST con lineas, igual que la salida de consola. */
    private String arbolComoTexto(Nodo raiz) {
        StringBuilder salida = new StringBuilder();
        dibujar(raiz, "", true, salida);
        return salida.toString();
    }

    private void dibujar(Nodo nodo, String prefijo, boolean esUltimo, StringBuilder salida) {
        if (nodo == null) {
            return;
        }
        salida.append(prefijo)
                .append(esUltimo ? "'-- " : "|-- ")
                .append(nodo.getEtiqueta().replace("\\n", " "))
                .append('\n');

        var hijos = nodo.getHijos();
        String prefijoHijos = prefijo + (esUltimo ? "    " : "|   ");
        for (int i = 0; i < hijos.size(); i++) {
            dibujar(hijos.get(i), prefijoHijos, i == hijos.size() - 1, salida);
        }
    }

    /* ============================ ARRANQUE =========================== */

    public static void lanzar() {
        // El tema se aplica ANTES de crear la ventana: Swing pinta cada
        // componente con el look and feel vigente al momento de construirlo.
        String tema = TemaOscuro.aplicar();
        System.out.println("Tema aplicado: " + tema);

        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal();
            ventana.imprimirEnConsola("Tema aplicado: " + tema);
            ventana.setVisible(true);
        });
    }
}