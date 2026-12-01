package com.inventario.app.utilidades;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

public class TemaEcosistemaUtil {

    private static final String PREF_MODO_OSCURO = "tema_modo_oscuro";
    private static final Preferences PREFS = Preferences.userNodeForPackage(TemaEcosistemaUtil.class);

    private static boolean modoOscuro = PREFS.getBoolean(PREF_MODO_OSCURO, true);
    private static final List<Runnable> oyentesCambioTema = new ArrayList<>();

    public static boolean isModoOscuro() {
        return modoOscuro;
    }

    public static void alternarTema() {
        setModoOscuro(!modoOscuro);
    }

    public static void setModoOscuro(boolean oscuro) {
        modoOscuro = oscuro;
        PREFS.putBoolean(PREF_MODO_OSCURO, oscuro);
        try {
            PREFS.flush();
        } catch (Exception ignored) {
        }
        for (Runnable oyente : new ArrayList<>(oyentesCambioTema)) {
            oyente.run();
        }
    }

    public static void registrarOyente(Runnable oyente) {
        if (oyente != null && !oyentesCambioTema.contains(oyente)) {
            oyentesCambioTema.add(oyente);
        }
    }

    public static void removerOyente(Runnable oyente) {
        oyentesCambioTema.remove(oyente);
    }

    /**
     * Aplica el tema a una ventana, registra su oyente de actualización y lo limpia
     * automáticamente al cerrarse la ventana para evitar fugas de memoria.
     */
    public static void vincularVentana(Window ventana, Runnable accionActualizar) {
        if (ventana == null) return;

        Runnable tarea = (accionActualizar != null)
                ? accionActualizar
                : () -> aplicarTemaVentana(ventana);

        tarea.run();
        registrarOyente(tarea);

        ventana.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                removerOyente(tarea);
            }
        });
    }

    // Paleta dinámica del ecosistema
    public static Color fondoPrincipal() {
        return modoOscuro ? new Color(18, 22, 29) : new Color(243, 244, 246);
    }

    public static Color fondoPanelLateral() {
        return modoOscuro ? new Color(34, 41, 51) : new Color(214, 221, 230);
    }

    public static Color fondoTarjeta() {
        return modoOscuro ? new Color(24, 29, 38) : Color.WHITE;
    }

    public static Color fondoInput() {
        return modoOscuro ? new Color(28, 34, 44) : Color.WHITE;
    }

    public static Color fondoEncabezadoTabla() {
        return modoOscuro ? new Color(31, 41, 55) : new Color(226, 232, 240);
    }

    public static Color bordeSutil() {
        return modoOscuro ? new Color(58, 70, 86) : new Color(203, 213, 225);
    }

    public static Color textoPrincipal() {
        return modoOscuro ? new Color(243, 244, 246) : new Color(17, 24, 39);
    }

    public static Color textoSecundario() {
        return modoOscuro ? new Color(156, 163, 175) : new Color(75, 85, 99);
    }

    public static Color acentoPrimario() {
        return new Color(37, 99, 235);
    }

    public static Color acentoPrimarioHover() {
        return new Color(29, 78, 216);
    }

    public static Color acentoSecundario() {
        return modoOscuro ? new Color(75, 85, 99) : new Color(100, 116, 139);
    }

    public static Color fondoBarraTitulo() {
        return modoOscuro ? new Color(243, 244, 246) : new Color(30, 41, 59);
    }

    public static Color textoBarraTitulo() {
        return modoOscuro ? new Color(31, 41, 55) : Color.WHITE;
    }

    /**
     * Aplica el tema actual a una ventana o diálogo completo.
     */
    public static void aplicarTemaVentana(Window ventana) {
        if (ventana == null) return;

        if (ventana instanceof JFrame frame) {
            frame.getContentPane().setBackground(fondoPrincipal());
            if (frame.getJMenuBar() != null) {
                aplicarTemaContenedor(frame.getJMenuBar());
            }
            aplicarTemaContenedor(frame.getContentPane());
        } else if (ventana instanceof JDialog dialog) {
            dialog.getContentPane().setBackground(fondoPrincipal());
            if (dialog.getJMenuBar() != null) {
                aplicarTemaContenedor(dialog.getJMenuBar());
            }
            aplicarTemaContenedor(dialog.getContentPane());
        }
        ventana.repaint();
    }

    /**
     * Aplica el tema actual de forma recursiva a los componentes estándar de un contenedor.
     * Respeta componentes marcados con putClientProperty("noTema", Boolean.TRUE).
     * Si un JPanel tiene putClientProperty("esTarjeta", Boolean.TRUE), usa fondoTarjeta().
     */
    public static void aplicarTemaContenedor(Container contenedor) {
        if (contenedor == null) return;

        for (Component comp : contenedor.getComponents()) {
            if (comp instanceof JComponent jc && Boolean.TRUE.equals(jc.getClientProperty("noTema"))) {
                continue;
            }

            if (comp instanceof JPanel panel) {
                if (panel.isOpaque()) {
                    boolean esTarjeta = Boolean.TRUE.equals(panel.getClientProperty("esTarjeta"));
                    panel.setBackground(esTarjeta ? fondoTarjeta() : fondoPrincipal());
                }
                if (panel.getBorder() instanceof TitledBorder tb) {
                    tb.setTitleColor(textoPrincipal());
                }
            } else if (comp instanceof JScrollPane scroll) {
                scroll.setBackground(fondoTarjeta());
                if (scroll.getViewport() != null) {
                    scroll.getViewport().setBackground(fondoTarjeta());
                }
                if (scroll.getBorder() instanceof TitledBorder tb) {
                    tb.setTitleColor(textoPrincipal());
                }
            } else if (comp instanceof JTable tabla) {
                tabla.setBackground(fondoTarjeta());
                tabla.setForeground(textoPrincipal());
                tabla.setGridColor(bordeSutil());
                JTableHeader header = tabla.getTableHeader();
                if (header != null) {
                    header.setBackground(fondoEncabezadoTabla());
                    header.setForeground(textoPrincipal());
                }
            } else if (comp instanceof JTextComponent textComp) {
                textComp.setBackground(fondoInput());
                textComp.setForeground(textoPrincipal());
                textComp.setCaretColor(textoPrincipal());
            } else if (comp instanceof JComboBox<?> combo) {
                combo.setBackground(fondoInput());
                combo.setForeground(textoPrincipal());
            } else if (comp instanceof JSpinner spinner) {
                spinner.setBackground(fondoInput());
                spinner.setForeground(textoPrincipal());
                if (spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
                    editor.getTextField().setBackground(fondoInput());
                    editor.getTextField().setForeground(textoPrincipal());
                    editor.getTextField().setCaretColor(textoPrincipal());
                }
            } else if (comp instanceof JCheckBox || comp instanceof JRadioButton) {
                comp.setForeground(textoPrincipal());
                if (comp instanceof JComponent jc) {
                    jc.setOpaque(false);
                }
            } else if (comp instanceof JTabbedPane tabs) {
                tabs.setBackground(fondoPrincipal());
                tabs.setForeground(textoPrincipal());
            } else if (comp instanceof JMenuBar menuBar) {
                menuBar.setBackground(fondoEncabezadoTabla());
                menuBar.setForeground(textoPrincipal());
            } else if (comp instanceof JMenu menu) {
                menu.setBackground(fondoEncabezadoTabla());
                menu.setForeground(textoPrincipal());
            } else if (comp instanceof JPopupMenu popup) {
                popup.setBackground(fondoTarjeta());
                popup.setForeground(textoPrincipal());
            } else if (comp instanceof JMenuItem item) {
                item.setBackground(fondoTarjeta());
                item.setForeground(textoPrincipal());
            } else if (comp instanceof JLabel lbl) {
                if (lbl.getForeground() == null || !esColorSemantico(lbl.getForeground())) {
                    lbl.setForeground(textoPrincipal());
                }
            }

            if (comp instanceof Container hijo) {
                aplicarTemaContenedor(hijo);
            }
        }
    }

    private static boolean esColorSemantico(Color c) {
        // Conserva alertas rojas, éxitos verdes y enlaces azules
        return (c.getRed() > 140 && c.getGreen() < 60 && c.getBlue() < 60)
                || (c.getGreen() > 110 && c.getRed() < 60)
                || (c.getBlue() > 170 && c.getRed() < 60);
    }
}