package com.inventario.app.utilidades;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableModel;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.awt.Component;

public final class ExportadorReporteUtil {

    private ExportadorReporteUtil() {
    }

    public static void exportarTablaACSV(Component parent, JTable tabla, String nombreBaseArchivo) {
        if (tabla == null || tabla.getRowCount() == 0) {
            JOptionPane.showMessageDialog(parent, "No hay registros visibles para exportar a CSV.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String base = limpiarNombreArchivo(nombreBaseArchivo);
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Exportar a CSV");
        chooser.setSelectedFile(new File(base + "_" + LocalDate.now() + ".csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("Archivos CSV (*.csv)", "csv"));

        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File destino = chooser.getSelectedFile();
            if (!destino.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
                destino = new File(destino.getAbsolutePath() + ".csv");
            }

            TableModel modelo = tabla.getModel();
            int cols = modelo.getColumnCount();

            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(destino), StandardCharsets.UTF_8))) {
                writer.write('\ufeff');

                for (int c = 0; c < cols; c++) {
                    if (c > 0) writer.write(";");
                    writer.write(escaparCSV(String.valueOf(modelo.getColumnName(c))));
                }
                writer.newLine();

                for (int r = 0; r < tabla.getRowCount(); r++) {
                    int modelRow = tabla.convertRowIndexToModel(r);
                    for (int c = 0; c < cols; c++) {
                        if (c > 0) writer.write(";");
                        Object val = modelo.getValueAt(modelRow, c);
                        writer.write(escaparCSV(val != null ? val.toString() : ""));
                    }
                    writer.newLine();
                }

                JOptionPane.showMessageDialog(
                        parent,
                        "Archivo CSV guardado correctamente en:\n" + destino.getAbsolutePath(),
                        "Exportación CSV Exitosa",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(
                        parent,
                        "Error al exportar a CSV:\n" + ex.getMessage(),
                        "Error de Exportación",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    public static void exportarTablaAPDF(Component parent, JTable tabla, String tituloReporte,
                                         String resumenPie, String nombreBaseArchivo) {
        if (tabla == null || tabla.getRowCount() == 0) {
            JOptionPane.showMessageDialog(parent, "No hay registros visibles para exportar a PDF.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String base = limpiarNombreArchivo(nombreBaseArchivo);
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Exportar a PDF");
        chooser.setSelectedFile(new File(base + "_" + LocalDate.now() + ".pdf"));
        chooser.setFileFilter(new FileNameExtensionFilter("Archivos PDF (*.pdf)", "pdf"));

        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File destino = chooser.getSelectedFile();
            if (!destino.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
                destino = new File(destino.getAbsolutePath() + ".pdf");
            }

            try {
                byte[] pdfBytes = construirPdf(tabla, tituloReporte, resumenPie);
                try (FileOutputStream fos = new FileOutputStream(destino)) {
                    fos.write(pdfBytes);
                }

                JOptionPane.showMessageDialog(
                        parent,
                        "Archivo PDF generado correctamente en:\n" + destino.getAbsolutePath(),
                        "Exportación PDF Exitosa",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(
                        parent,
                        "Error al generar el PDF:\n" + ex.getMessage(),
                        "Error de Exportación",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    private static byte[] construirPdf(JTable tabla, String tituloReporte, String resumenPie) throws IOException {
        TableModel modelo = tabla.getModel();
        int cols = modelo.getColumnCount();
        int rows = tabla.getRowCount();
        String fechaGen = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        List<String> lineas = new ArrayList<>();
        lineas.add("Sistema de Gestion de Inventario - v2.5.0");
        lineas.add(normalizarPdfTexto(tituloReporte) + " | Generado: " + fechaGen);
        lineas.add("--------------------------------------------------------------------------------");

        StringBuilder enc = new StringBuilder();
        for (int c = 0; c < cols; c++) {
            if (c > 0) enc.append(" | ");
            enc.append(normalizarPdfTexto(String.valueOf(modelo.getColumnName(c))));
        }
        lineas.add(enc.toString());
        lineas.add("--------------------------------------------------------------------------------");

        for (int r = 0; r < rows; r++) {
            int modelRow = tabla.convertRowIndexToModel(r);
            StringBuilder fila = new StringBuilder();
            for (int c = 0; c < cols; c++) {
                if (c > 0) fila.append(" | ");
                Object v = modelo.getValueAt(modelRow, c);
                fila.append(normalizarPdfTexto(v != null ? v.toString() : ""));
            }
            lineas.add(fila.toString());
        }

        if (resumenPie != null && !resumenPie.trim().isEmpty()) {
            lineas.add("--------------------------------------------------------------------------------");
            lineas.add(normalizarPdfTexto(resumenPie.trim()));
        }

        int lineasPorPagina = 46;
        List<List<String>> paginas = new ArrayList<>();
        for (int i = 0; i < lineas.size(); i += lineasPorPagina) {
            paginas.add(lineas.subList(i, Math.min(lineas.size(), i + lineasPorPagina)));
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);

        escribirAscii(out, "%PDF-1.4\n");

        int objCatalog = 1;
        int objPages = 2;
        int objFont = 3;

        List<String> contentStreams = new ArrayList<>();
        for (List<String> pag : paginas) {
            StringBuilder stream = new StringBuilder();
            stream.append("BT\n/F1 9 Tf\n36 756 Td\n15 TL\n");
            for (int idx = 0; idx < pag.size(); idx++) {
                String txt = escaparCadenaPdf(pag.get(idx));
                if (idx == 0) {
                    stream.append("(").append(txt).append(") Tj\n");
                } else {
                    stream.append("T* (").append(txt).append(") Tj\n");
                }
            }
            stream.append("ET\n");
            contentStreams.add(stream.toString());
        }

        offsets.add(out.size());
        escribirAscii(out, objCatalog + " 0 obj\n<< /Type /Catalog /Pages " + objPages + " 0 R >>\nendobj\n");

        StringBuilder kids = new StringBuilder();
        for (int p = 0; p < paginas.size(); p++) {
            int pageId = 5 + (p * 2);
            kids.append(pageId).append(" 0 R ");
        }
        offsets.add(out.size());
        escribirAscii(out, objPages + " 0 obj\n<< /Type /Pages /Kids [ " + kids.toString().trim() + " ] /Count " + paginas.size() + " >>\nendobj\n");

        offsets.add(out.size());
        escribirAscii(out, objFont + " 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        for (int p = 0; p < paginas.size(); p++) {
            int contentId = 4 + (p * 2);
            int pageId = 5 + (p * 2);
            byte[] stBytes = contentStreams.get(p).getBytes(StandardCharsets.ISO_8859_1);

            offsets.add(out.size());
            escribirAscii(out, contentId + " 0 obj\n<< /Length " + stBytes.length + " >>\nstream\n");
            out.write(stBytes);
            escribirAscii(out, "\nendstream\nendobj\n");

            offsets.add(out.size());
            escribirAscii(out, pageId + " 0 obj\n<< /Type /Page /Parent " + objPages + " 0 R /MediaBox [0 0 612 792] "
                    + "/Resources << /Font << /F1 " + objFont + " 0 R >> >> /Contents " + contentId + " 0 R >>\nendobj\n");
        }

        int totalObjs = offsets.size() - 1;
        int xrefPos = out.size();
        escribirAscii(out, "xref\n0 " + (totalObjs + 1) + "\n");
        escribirAscii(out, "0000000000 65535 f \n");
        for (int i = 1; i <= totalObjs; i++) {
            escribirAscii(out, String.format(Locale.US, "%010d 00000 n \n", offsets.get(i)));
        }

        escribirAscii(out, "trailer\n<< /Size " + (totalObjs + 1) + " /Root " + objCatalog + " 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF\n");
        return out.toByteArray();
    }

    private static void escribirAscii(ByteArrayOutputStream out, String texto) throws IOException {
        out.write(texto.getBytes(StandardCharsets.ISO_8859_1));
    }

    private static String limpiarNombreArchivo(String nombre) {
        if (nombre == null) return "reporte";
        String limpio = nombre.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_|_$", "");
        return limpio.isEmpty() ? "reporte" : limpio;
    }

    private static String normalizarPdfTexto(String texto) {
        if (texto == null) return "";
        return texto
                .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u')
                .replace('Á', 'A').replace('É', 'E').replace('Í', 'I').replace('Ó', 'O').replace('Ú', 'U')
                .replace('ñ', 'n').replace('Ñ', 'N')
                .replace('—', '-').replace('–', '-')
                .replaceAll("[^\\x20-\\x7E]", " ");
    }

    private static String escaparCadenaPdf(String texto) {
        if (texto == null) return "";
        return texto.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static String escaparCSV(String texto) {
        if (texto == null) return "";
        return texto.replace(";", ",").replace("\n", " ").replace("\r", " ").trim();
    }
}