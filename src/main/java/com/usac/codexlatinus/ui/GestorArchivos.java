package com.usac.codexlatinus.ui;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

import java.awt.Component;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class GestorArchivos {

    public static final String EXT_FUENTE     = "lat";
    public static final String EXT_TRADUCIDO  = "pig";

    private Path archivoActual;
    private boolean modificado;

    public Path getArchivoActual()   { return archivoActual; }
    public boolean estaModificado()  { return modificado; }
    public void marcarModificado()   { this.modificado = true; }

    /** Nombre para mostrar en el titulo de la ventana. */
    public String getNombreParaTitulo() {
        String nombre = archivoActual == null
                ? "sin titulo.lat"
                : archivoActual.getFileName().toString();
        return modificado ? nombre + " *" : nombre;
    }

    public void nuevo() {
        archivoActual = null;
        modificado = false;
    }

    /** Abre un .lat y devuelve su contenido, o null si se cancelo o fallo la lectura. */
    public String abrir(Component padre) {
        JFileChooser selector = crearSelector("Abrir archivo Codex Latinus",
                "Archivos Codex Latinus (*.lat)", EXT_FUENTE);

        if (selector.showOpenDialog(padre) != JFileChooser.APPROVE_OPTION) {
            return null;
        }

        Path ruta = selector.getSelectedFile().toPath();
        try {
            String contenido = Files.readString(ruta, StandardCharsets.UTF_8);
            archivoActual = ruta;
            modificado = false;
            return contenido;
        } catch (IOException e) {
            error(padre, "No se pudo abrir el archivo:\n" + e.getMessage());
            return null;
        }
    }

    /** Guarda sobre el archivo actual; si no hay, se comporta como guardarComo. */
    public boolean guardar(Component padre, String contenido) {
        if (archivoActual == null) {
            return guardarComo(padre, contenido);
        }
        return escribir(padre, archivoActual, contenido, true);
    }

    public boolean guardarComo(Component padre, String contenido) {
        JFileChooser selector = crearSelector("Guardar archivo Codex Latinus",
                "Archivos Codex Latinus (*.lat)", EXT_FUENTE);

        if (selector.showSaveDialog(padre) != JFileChooser.APPROVE_OPTION) {
            return false;
        }

        Path ruta = asegurarExtension(selector.getSelectedFile().toPath(), EXT_FUENTE);
        if (!confirmarSobrescritura(padre, ruta)) {
            return false;
        }
        return escribir(padre, ruta, contenido, true);
    }

    /** Exporta la traduccion a un .pig sin cambiar el archivo .lat actual. */
    public boolean exportarPigLatin(Component padre, String contenido) {
        JFileChooser selector = crearSelector("Guardar traduccion a PigLatin",
                "Archivos PigLatin (*.pig)", EXT_TRADUCIDO);

        if (archivoActual != null) {
            String base = archivoActual.getFileName().toString().replaceAll("\\.lat$", "");
            selector.setSelectedFile(
                    archivoActual.resolveSibling(base + "." + EXT_TRADUCIDO).toFile());
        }

        if (selector.showSaveDialog(padre) != JFileChooser.APPROVE_OPTION) {
            return false;
        }

        Path ruta = asegurarExtension(selector.getSelectedFile().toPath(), EXT_TRADUCIDO);
        if (!confirmarSobrescritura(padre, ruta)) {
            return false;
        }
        return escribir(padre, ruta, contenido, false);
    }

    /** Pregunta que hacer con los cambios pendientes; true si se puede continuar. */
    public boolean confirmarDescartarCambios(Component padre, String contenidoActual) {
        if (!modificado) {
            return true;
        }
        int respuesta = JOptionPane.showConfirmDialog(padre,
                "El archivo tiene cambios sin guardar.\n¿Desea guardarlos?",
                "Cambios sin guardar",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);

        return switch (respuesta) {
            case JOptionPane.YES_OPTION -> guardar(padre, contenidoActual);
            case JOptionPane.NO_OPTION  -> true;
            default                     -> false;   // cancelar o cerrar el dialogo
        };
    }


    private boolean escribir(Component padre, Path ruta, String contenido, boolean esArchivoPrincipal) {
        try {
            if (ruta.getParent() != null) {
                Files.createDirectories(ruta.getParent());
            }
            Files.writeString(ruta, contenido, StandardCharsets.UTF_8);
            if (esArchivoPrincipal) {
                archivoActual = ruta;
                modificado = false;
            }
            return true;
        } catch (IOException e) {
            error(padre, "No se pudo guardar el archivo:\n" + e.getMessage());
            return false;
        }
    }

    private JFileChooser crearSelector(String titulo, String descripcion, String extension) {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle(titulo);
        selector.setAcceptAllFileFilterUsed(false);
        selector.setFileFilter(new FileNameExtensionFilter(descripcion, extension));
        if (archivoActual != null && archivoActual.getParent() != null) {
            selector.setCurrentDirectory(archivoActual.getParent().toFile());
        }
        return selector;
    }

    /** Agrega la extension si el usuario no la escribio. */
    private Path asegurarExtension(Path ruta, String extension) {
        String nombre = ruta.getFileName().toString();
        if (nombre.toLowerCase().endsWith("." + extension)) {
            return ruta;
        }
        return ruta.resolveSibling(nombre + "." + extension);
    }

    private boolean confirmarSobrescritura(Component padre, Path ruta) {
        if (!Files.exists(ruta)) {
            return true;
        }
        int respuesta = JOptionPane.showConfirmDialog(padre,
                "El archivo ya existe:\n" + ruta.getFileName() + "\n¿Desea reemplazarlo?",
                "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return respuesta == JOptionPane.YES_OPTION;
    }

    private void error(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
