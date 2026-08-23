package com.usac.codexlatinus.grafico;

import com.usac.codexlatinus.ast.Nodo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Genera la grafica del AST en formato DOT (Graphviz).
 *
 * Como Nodo expone getEtiqueta() y getHijos(), todo el recorrido es una sola
 * funcion recursiva: no hace falta un metodo por cada tipo de nodo, y agregar
 * un nodo nuevo al AST no obliga a tocar esta clase.
 *
 * Se puede exportar a PNG o a SVG:
 *   PNG  comodo para arboles chicos, se puede mostrar dentro de la aplicacion
 *   SVG  es vectorial, asi que un arbol grande se puede acercar sin que se
 *        pixele; se abre en el navegador, que ademas permite buscar texto
 *
 * Requiere graphviz instalado:
 *      sudo dnf install graphviz
 * Si no esta, igual se genera el .dot y se puede abrir en https://dreampuf.github.io/GraphvizOnline
 */
public class GeneradorDot {

    /** Formatos de salida soportados. */
    public enum Formato {
        PNG("png", "Imagen PNG"),
        SVG("svg", "Imagen vectorial SVG");

        private final String extension;
        private final String descripcion;

        Formato(String extension, String descripcion) {
            this.extension = extension;
            this.descripcion = descripcion;
        }

        public String getExtension()   { return extension; }
        public String getDescripcion() { return descripcion; }

        /** Bandera -T que espera el comando dot. */
        public String getBandera() { return "-T" + extension; }
    }

    private final StringBuilder dot = new StringBuilder();
    private int contador = 0;

    /** Devuelve el codigo DOT del arbol que cuelga de la raiz. */
    public String generar(Nodo raiz) {
        dot.setLength(0);
        contador = 0;

        dot.append("digraph AST {\n");
        dot.append("    graph [rankdir=TB, bgcolor=\"#1e1e1e\", splines=ortho, nodesep=0.35];\n");
        dot.append("    node  [shape=box, style=\"rounded,filled\", fillcolor=\"#2d2d30\",\n");
        dot.append("           color=\"#569cd6\", fontcolor=\"#d4d4d4\", fontname=\"Consolas\", fontsize=11];\n");
        dot.append("    edge  [color=\"#858585\", arrowsize=0.7];\n\n");

        if (raiz != null) {
            recorrer(raiz);
        } else {
            dot.append("    vacio [label=\"(sin AST)\"];\n");
        }

        dot.append("}\n");
        return dot.toString();
    }

    /** Emite el nodo, sus hijos y las aristas. Devuelve el id asignado al nodo. */
    private String recorrer(Nodo nodo) {
        String id = "n" + (contador++);

        dot.append("    ").append(id)
                .append(" [label=\"").append(escapar(nodo.getEtiqueta())).append("\"];\n");

        for (Nodo hijo : nodo.getHijos()) {
            if (hijo == null) {
                continue;
            }
            String idHijo = recorrer(hijo);
            dot.append("    ").append(id).append(" -> ").append(idHijo).append(";\n");
        }
        return id;
    }

    /** Escapa lo que rompe el formato DOT. Los \\n intencionales se respetan. */
    private String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("\\", "\\\\")
                .replace("\\\\n", "\\n")   // recupera los saltos que puso el nodo
                .replace("\"", "\\\"")
                .replace("\r", "")
                .replace("\n", "\\n");
    }

    /** Guarda el archivo .dot. */
    public Path guardarDot(Nodo raiz, Path destino) throws IOException {
        Files.createDirectories(destino.toAbsolutePath().getParent());
        Files.writeString(destino, generar(raiz), StandardCharsets.UTF_8);
        return destino;
    }

    /**
     * Genera la imagen invocando graphviz.
     *
     * @param raiz     raiz del AST
     * @param carpeta  donde dejar los archivos
     * @param nombre   nombre base, sin extension
     * @param formato  PNG o SVG
     * @return la ruta de la imagen, o null si graphviz no esta instalado
     */
    public Path generarImagen(Nodo raiz, Path carpeta, String nombre, Formato formato)
            throws IOException, InterruptedException {

        Path archivoDot = carpeta.resolve(nombre + ".dot");
        Path destino = carpeta.resolve(nombre + "." + formato.getExtension());
        guardarDot(raiz, archivoDot);

        try {
            Process proceso = new ProcessBuilder(
                    "dot", formato.getBandera(), archivoDot.toString(), "-o", destino.toString())
                    .redirectErrorStream(true)
                    .start();

            // Un AST grande en SVG puede tardar mas que en PNG.
            if (!proceso.waitFor(60, TimeUnit.SECONDS)) {
                proceso.destroyForcibly();
                return null;
            }
            return proceso.exitValue() == 0 ? destino : null;

        } catch (IOException e) {
            // graphviz no esta instalado: queda el .dot, que ya es utilizable.
            return null;
        }
    }

    /** Atajo que conserva el comportamiento anterior: PNG en la ruta indicada. */
    public Path generarImagen(Nodo raiz, Path destinoPng) throws IOException, InterruptedException {
        String nombre = destinoPng.getFileName().toString().replaceAll("\\.png$", "");
        Path carpeta = destinoPng.toAbsolutePath().getParent();
        return generarImagen(raiz, carpeta, nombre, Formato.PNG);
    }
}