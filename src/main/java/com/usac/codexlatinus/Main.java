package com.usac.codexlatinus;

import com.usac.codexlatinus.ast.Nodo;
import com.usac.codexlatinus.errores.ErrorCompilacion;
import com.usac.codexlatinus.grafico.GeneradorDot;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ejecutor de consola para probar el analisis mientras se construye la interfaz.
 *
 * Uso:  java -jar codex-latinus-1.0.0.jar entradas/ejemplo_completo.lat
 *
 * Cuando la interfaz este lista, esta clase abrira la ventana principal
 * si no se recibe ningun argumento.
 */
public class Main {

    public static void main(String[] args) throws Exception {

        // Sin argumentos se abre la interfaz grafica; con un archivo se analiza
        // desde consola, que es mas comodo para probar rapido.
        if (args.length == 0) {
            com.usac.codexlatinus.ui.VentanaPrincipal.lanzar();
            return;
        }

        Path ruta = Path.of(args[0]);
        if (!Files.exists(ruta)) {
            System.err.println("No se encontro el archivo: " + ruta.toAbsolutePath());
            return;
        }

        String fuente = Files.readString(ruta, StandardCharsets.UTF_8);

        Compilador compilador = new Compilador();
        boolean exito = compilador.analizar(fuente);

        System.out.println("=".repeat(70));
        System.out.println("  CODEX LATINUS - Analisis de " + ruta.getFileName());
        System.out.println("=".repeat(70));

        if (exito) {
            System.out.println("\nAnalisis: CORRECTO (0 errores)\n");
            System.out.println("AST generado:");
            imprimirArbol(compilador.getAst(), "", true);

            Path png = Path.of("reportes", "ast.png");
            Path resultado = new GeneradorDot().generarImagen(compilador.getAst(), png);
            System.out.println();
            if (resultado != null) {
                System.out.println("Grafica del AST: " + resultado.toAbsolutePath());
            } else {
                System.out.println("Archivo DOT generado en reportes/ast.dot");
                System.out.println("(instala graphviz para el PNG:  sudo dnf install graphviz)");
            }
        } else {
            System.out.println("\nSe encontraron " + compilador.getErrores().cantidad() + " error(es):\n");
            for (ErrorCompilacion error : compilador.getErrores().getErrores()) {
                System.out.println("  " + error);
            }
        }
        System.out.println();
    }

    /** Dibuja el AST en consola con lineas, para revisarlo sin abrir la imagen. */
    private static void imprimirArbol(Nodo nodo, String prefijo, boolean esUltimo) {
        if (nodo == null) {
            return;
        }
        System.out.println(prefijo + (esUltimo ? "'-- " : "|-- ")
                + nodo.getEtiqueta().replace("\\n", " "));

        java.util.List<Nodo> hijos = nodo.getHijos();
        String prefijoHijos = prefijo + (esUltimo ? "    " : "|   ");
        for (int i = 0; i < hijos.size(); i++) {
            imprimirArbol(hijos.get(i), prefijoHijos, i == hijos.size() - 1);
        }
    }
}
