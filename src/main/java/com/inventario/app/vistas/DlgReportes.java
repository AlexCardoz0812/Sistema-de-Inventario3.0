package com.inventario.app.vistas;

import com.inventario.app.modelos.Movimiento;
import com.inventario.app.modelos.Producto;
import com.inventario.app.servicio.InventarioService;
import com.inventario.app.utilidades.ExportadorReporteUtil;
import com.inventario.app.utilidades.SeguridadUtil;
import com.inventario.app.utilidades.TemaEcosistemaUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DlgReportes extends JDialog {

    private static final String REPORTE_CATALOGO = "Catálogo Completo (Inventario)";
    private static final String REPORTE_REPOSICION = "Reposición (Stock Bajo y Agotados)";
    private static final String REPORTE_VALORIZACION = "Valorización de Inventario";
    private static final String REPORTE_KARDEX = "Historial de Movimientos (Kárdex)";

    private final InventarioService servicio;
    private final boolean esPrivilegiado;
    private JComboBox<String> cmbTipoReporte;
    private JComboBox<String> cmbFiltroTipoMov;
    private JTextField txtFiltroTexto;
    private JPanel panelFiltrosKardex;
    private JButton btnActualizar;
    private JButton btnExportarCSV;
    private JButton btnExportarPDF;
    private JButton btnCerrar;
    private JTable tablaReporte;
    private DefaultTableModel modeloTabla;
    private JLabel lblResumenInferior;
    private Timer timerDebounce;

    public DlgReportes(Frame owner, InventarioService servicio) {
        this(owner, servicio, true);
    }

    public DlgReportes(Frame owner, InventarioService servicio, boolean esPrivilegiado) {
        super(owner, "Reportes y Kárdex del Inventario — v3.0.0", true);
        this.servicio = (servicio != null) ? servicio : new InventarioService();
        this.esPrivilegiado = esPrivilegiado;
        configurarVentana();
        cargarReporteActual();
    }

    private void configurarVentana() {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        SeguridadUtil.aplicarIcono(this);
        setSize(1080, 620);
        setMinimumSize(new Dimension(980, 560));
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout(10, 10));
        SeguridadUtil.vincularCierreConEsc(this, this.getRootPane());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (cmbTipoReporte != null) {
                    cmbTipoReporte.requestFocusInWindow();
                }
            }
        });

        // Contenedor norte de 2 niveles para que ningún botón quede oculto o cortado
        JPanel panelSuperior = new JPanel();
        panelSuperior.setLayout(new BoxLayout(panelSuperior, BoxLayout.Y_AXIS));
        panelSuperior.setBorder(BorderFactory.createTitledBorder("Selección de Vista, Exportación y Filtros"));

        // Fila 1: Selector de reporte a la izquierda + Botones de acción y exportación a la derecha
        JPanel filaPrincipal = new JPanel(new BorderLayout(10, 0));
        filaPrincipal.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JPanel panelVistaIzq = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel lblVista = new JLabel("Vista:");
        lblVista.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblVista.setDisplayedMnemonic(KeyEvent.VK_V);
        lblVista.setDisplayedMnemonicIndex(0);
        panelVistaIzq.add(lblVista);

        cmbTipoReporte = new JComboBox<>(esPrivilegiado
                ? new String[]{REPORTE_CATALOGO, REPORTE_REPOSICION, REPORTE_VALORIZACION, REPORTE_KARDEX}
                : new String[]{REPORTE_KARDEX}
        );
        cmbTipoReporte.setPreferredSize(new Dimension(285, 32));
        cmbTipoReporte.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbTipoReporte.addActionListener(e -> {
            actualizarVisibilidadFiltros();
            cargarReporteActual();
        });
        lblVista.setLabelFor(cmbTipoReporte);
        panelVistaIzq.add(cmbTipoReporte);
        filaPrincipal.add(panelVistaIzq, BorderLayout.WEST);

        JPanel panelBotonesDer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));

        btnActualizar = crearBoton3D("Actualizar", null, 14);
        btnActualizar.setPreferredSize(new Dimension(122, 34));
        btnActualizar.setMnemonic(KeyEvent.VK_A);
        btnActualizar.setDisplayedMnemonicIndex(0);
        btnActualizar.setToolTipText("Recargar datos del reporte (Alt+A o F5)");
        btnActualizar.addActionListener(e -> cargarReporteActual());
        panelBotonesDer.add(btnActualizar);

        btnExportarCSV = crearBoton3D("Exportar CSV", new Color(16, 185, 129), 14);
        btnExportarCSV.setPreferredSize(new Dimension(136, 34));
        btnExportarCSV.setMnemonic(KeyEvent.VK_E);
        btnExportarCSV.setDisplayedMnemonicIndex(0);
        btnExportarCSV.setToolTipText("Exportar tabla actual a archivo CSV (Alt+E)");
        btnExportarCSV.addActionListener(e ->
                ExportadorReporteUtil.exportarTablaACSV(this, tablaReporte, obtenerNombreBase())
        );
        panelBotonesDer.add(btnExportarCSV);

        btnExportarPDF = crearBoton3D("Exportar PDF", new Color(220, 38, 38), 14);
        btnExportarPDF.setPreferredSize(new Dimension(136, 34));
        btnExportarPDF.setMnemonic(KeyEvent.VK_P);
        btnExportarPDF.setDisplayedMnemonicIndex(9);
        btnExportarPDF.setToolTipText("Exportar reporte actual a documento PDF (Alt+P)");
        btnExportarPDF.addActionListener(e ->
                ExportadorReporteUtil.exportarTablaAPDF(
                        this,
                        tablaReporte,
                        String.valueOf(cmbTipoReporte.getSelectedItem()),
                        lblResumenInferior.getText(),
                        obtenerNombreBase()
                )
        );
        panelBotonesDer.add(btnExportarPDF);

        SeguridadUtil.habilitarNavegacionFlechas(panelBotonesDer);
        filaPrincipal.add(panelBotonesDer, BorderLayout.EAST);
        panelSuperior.add(filaPrincipal);

        // Fila 2: Filtros exclusivos de Kárdex (se muestra u oculta limpia y dinámicamente)
        panelFiltrosKardex = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        panelFiltrosKardex.setBorder(BorderFactory.createEmptyBorder(2, 8, 4, 8));

        JLabel lblFiltroTipo = new JLabel("Tipo de Movimiento:");
        lblFiltroTipo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblFiltroTipo.setDisplayedMnemonic(KeyEvent.VK_T);
        lblFiltroTipo.setDisplayedMnemonicIndex(0);
        panelFiltrosKardex.add(lblFiltroTipo);

        cmbFiltroTipoMov = new JComboBox<>(new String[]{
                "TODOS", "ENTRADA", "SALIDA", "CREACION", "MODIFICACION", "ELIMINACION", "SALDO_INICIAL"
        });
        cmbFiltroTipoMov.setPreferredSize(new Dimension(165, 30));
        cmbFiltroTipoMov.addActionListener(e -> cargarReporteActual());
        lblFiltroTipo.setLabelFor(cmbFiltroTipoMov);
        panelFiltrosKardex.add(cmbFiltroTipoMov);

        JLabel lblFiltroTexto = new JLabel("Buscar:");
        lblFiltroTexto.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblFiltroTexto.setDisplayedMnemonic(KeyEvent.VK_B);
        lblFiltroTexto.setDisplayedMnemonicIndex(0);
        panelFiltrosKardex.add(lblFiltroTexto);

        txtFiltroTexto = new JTextField(26);
        txtFiltroTexto.setPreferredSize(new Dimension(260, 30));
        txtFiltroTexto.setToolTipText("Filtra por código, producto, usuario o motivo (Ctrl+F)");
        lblFiltroTexto.setLabelFor(txtFiltroTexto);
        panelFiltrosKardex.add(txtFiltroTexto);

        panelSuperior.add(panelFiltrosKardex);
        add(panelSuperior, BorderLayout.NORTH);

        // Tabla central
        modeloTabla = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaReporte = new JTable(modeloTabla);
        tablaReporte.setRowHeight(25);
        tablaReporte.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(tablaReporte), BorderLayout.CENTER);

        // Barra inferior: Resumen a la izquierda + Botón Cerrar a la derecha
        JPanel panelInferior = new JPanel(new BorderLayout(10, 0));
        panelInferior.setBorder(BorderFactory.createEmptyBorder(6, 12, 10, 12));

        lblResumenInferior = new JLabel("Registros: 0");
        lblResumenInferior.setFont(new Font("Segoe UI", Font.BOLD, 13));
        panelInferior.add(lblResumenInferior, BorderLayout.WEST);

        btnCerrar = crearBoton3D("Cerrar", null, 14);
        btnCerrar.setPreferredSize(new Dimension(120, 36));
        btnCerrar.setMnemonic(KeyEvent.VK_C);
        btnCerrar.setDisplayedMnemonicIndex(0);
        btnCerrar.setToolTipText("Cerrar ventana de reportes (Alt+C o ESC)");
        btnCerrar.addActionListener(e -> dispose());
        panelInferior.add(btnCerrar, BorderLayout.EAST);

        SeguridadUtil.habilitarNavegacionFlechas(panelInferior);
        add(panelInferior, BorderLayout.SOUTH);

        configurarAtajosTeclado();

        timerDebounce = new Timer(200, e -> cargarReporteActual());
        timerDebounce.setRepeats(false);

        txtFiltroTexto.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                timerDebounce.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                timerDebounce.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                timerDebounce.restart();
            }
        });

        actualizarVisibilidadFiltros();
        TemaEcosistemaUtil.vincularVentana(this, this::aplicarTemaDialogo);
        SeguridadUtil.aplicarBarraTitulo3D(this, getTitle(), this::dispose);
    }

    private void configurarAtajosTeclado() {
        InputMap im = this.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = this.getRootPane().getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refrescarReporte");
        am.put("refrescarReporte", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cargarReporteActual();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "enfocarBusquedaKardex");
        am.put("enfocarBusquedaKardex", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (panelFiltrosKardex.isVisible()) {
                    txtFiltroTexto.requestFocusInWindow();
                    txtFiltroTexto.selectAll();
                } else {
                    cmbTipoReporte.requestFocusInWindow();
                }
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, InputEvent.ALT_DOWN_MASK), "menuSistemaAltEspacio");
        am.put("menuSistemaAltEspacio", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                mostrarMenuVentanaAltEspacio();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaReportes");
        am.put("alternarTemaReportes", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                TemaEcosistemaUtil.alternarTema();
            }
        });
    }

    private void mostrarMenuVentanaAltEspacio() {
        if (!isShowing()) {
            return;
        }
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(TemaEcosistemaUtil.fondoPanelLateral());
        menu.setForeground(TemaEcosistemaUtil.textoPrincipal());
        menu.setBorder(BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1));

        if (getOwner() instanceof Frame framePadre) {
            JMenuItem itemMin = new JMenuItem("Minimizar");
            itemMin.setMnemonic(KeyEvent.VK_N);
            itemMin.addActionListener(e -> {
                setVisible(false);
                framePadre.setExtendedState(framePadre.getExtendedState() | Frame.ICONIFIED);
            });
            menu.add(itemMin);
            menu.addSeparator();
        }

        JMenuItem itemCerrar = new JMenuItem("Cerrar");
        itemCerrar.setMnemonic(KeyEvent.VK_C);
        itemCerrar.addActionListener(e -> dispose());
        menu.add(itemCerrar);

        menu.show(getRootPane(), 12, 12);
        SwingUtilities.invokeLater(menu::requestFocusInWindow);
    }

    private JButton crearBoton3D(String texto, Color colorPersonalizado, int radio) {
        final float[] elevacion = {0f};
        final boolean[] hover = {false};

        JButton btn = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                boolean presionado = getModel().isArmed() && getModel().isPressed();
                boolean enfocado = isFocusOwner();
                boolean habilitado = isEnabled();
                boolean oscuro = TemaEcosistemaUtil.isModoOscuro();

                float factorActivo = Math.max(elevacion[0], enfocado ? 0.85f : 0f);

                Color baseReposo = (colorPersonalizado != null)
                        ? colorPersonalizado
                        : TemaEcosistemaUtil.acentoSecundario();
                Color baseHover = aclararColor(baseReposo, 22);
                Color base = mezclarColor(baseReposo, baseHover, factorActivo);

                if (!habilitado) {
                    base = new Color(base.getRed(), base.getGreen(), base.getBlue(), 105);
                }

                int offsetY = presionado ? 3 : Math.round(1.5f * (1f - factorActivo));
                int altoCuerpo = h - 4;

                if (!presionado && habilitado) {
                    int sombraOffset = 2 + Math.round(2f * factorActivo);
                    int alphaSombra = (oscuro ? 105 : 50) + Math.round(45f * factorActivo);
                    g2.setColor(new Color(0, 0, 0, Math.min(200, alphaSombra)));
                    g2.fillRoundRect(2, offsetY + sombraOffset, w - 4, altoCuerpo, radio, radio);

                    g2.setColor(oscurecerColor(base, 36));
                    g2.fillRoundRect(1, offsetY + 2, w - 2, altoCuerpo, radio, radio);
                }

                int brilloExtra = Math.round(14f * factorActivo);
                Color topColor = presionado
                        ? oscurecerColor(base, 14)
                        : aclararColor(base, 24 + brilloExtra);
                Color bottomColor = presionado
                        ? aclararColor(base, 10)
                        : oscurecerColor(base, 20);

                g2.setPaint(new GradientPaint(0, offsetY, topColor, 0, offsetY + altoCuerpo, bottomColor));
                g2.fillRoundRect(1, offsetY, w - 2, altoCuerpo, radio, radio);

                if (habilitado) {
                    int alphaBisel = presionado ? 25 : (65 + Math.round(55f * factorActivo));
                    g2.setColor(new Color(255, 255, 255, Math.min(180, alphaBisel)));
                    g2.drawRoundRect(1, offsetY, w - 3, altoCuerpo - 1, radio, radio);
                }

                if (enfocado && habilitado) {
                    g2.setColor(new Color(255, 255, 255, 225));
                    g2.setStroke(new BasicStroke(2f));
                    int radioInterno = Math.max(6, radio - 4);
                    g2.drawRoundRect(3, offsetY + 2, w - 7, altoCuerpo - 5, radioInterno, radioInterno);
                }

                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                String txt = getText();
                int tx = (w - fm.stringWidth(txt)) / 2;
                int ty = offsetY + ((altoCuerpo - fm.getHeight()) / 2) + fm.getAscent();

                g2.setColor(new Color(0, 0, 0, habilitado ? 65 : 25));
                g2.drawString(txt, tx, ty + 1);

                Color colorTexto = habilitado ? getForeground() : new Color(220, 220, 220, 160);
                g2.setColor(colorTexto);
                g2.drawString(txt, tx, ty);

                int idxMnem = getDisplayedMnemonicIndex();
                if (idxMnem >= 0 && idxMnem < txt.length()) {
                    int subX = tx + fm.stringWidth(txt.substring(0, idxMnem));
                    int subW = fm.charWidth(txt.charAt(idxMnem));
                    g2.setStroke(new BasicStroke(1.3f));
                    g2.drawLine(subX, ty + 2, subX + subW, ty + 2);
                }

                g2.dispose();
            }
        };

        Timer animador = new Timer(15, e -> {
            if (hover[0] && elevacion[0] < 1f) {
                elevacion[0] = Math.min(1f, elevacion[0] + 0.18f);
                btn.repaint();
            } else if (!hover[0] && elevacion[0] > 0f) {
                elevacion[0] = Math.max(0f, elevacion[0] - 0.18f);
                btn.repaint();
            } else {
                ((Timer) e.getSource()).stop();
            }
        });

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    hover[0] = true;
                    animador.start();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover[0] = false;
                animador.start();
            }
        });

        btn.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                btn.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                btn.repaint();
            }
        });

        btn.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "pressed");
        btn.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0, true), "released");

        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setMargin(new Insets(6, 12, 7, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private Color mezclarColor(Color c1, Color c2, float t) {
        int r = (int) (c1.getRed() + (c2.getRed() - c1.getRed()) * t);
        int g = (int) (c1.getGreen() + (c2.getGreen() - c1.getGreen()) * t);
        int b = (int) (c1.getBlue() + (c2.getBlue() - c1.getBlue()) * t);
        return new Color(r, g, b);
    }

    private Color aclararColor(Color c, int delta) {
        return new Color(
                Math.min(255, c.getRed() + delta),
                Math.min(255, c.getGreen() + delta),
                Math.min(255, c.getBlue() + delta),
                c.getAlpha()
        );
    }

    private Color oscurecerColor(Color c, int delta) {
        return new Color(
                Math.max(0, c.getRed() - delta),
                Math.max(0, c.getGreen() - delta),
                Math.max(0, c.getBlue() - delta),
                c.getAlpha()
        );
    }

    private void aplicarTemaDialogo() {
        TemaEcosistemaUtil.aplicarTemaVentana(this);

        tablaReporte.setSelectionBackground(TemaEcosistemaUtil.acentoPrimario());
        tablaReporte.setSelectionForeground(Color.WHITE);
        tablaReporte.repaint();

        lblResumenInferior.setForeground(TemaEcosistemaUtil.textoPrincipal());

        btnActualizar.repaint();
        btnExportarCSV.repaint();
        btnExportarPDF.repaint();
        btnCerrar.repaint();
    }

    private void actualizarVisibilidadFiltros() {
        boolean esKardex = REPORTE_KARDEX.equals(cmbTipoReporte.getSelectedItem());
        panelFiltrosKardex.setVisible(esKardex);
        btnExportarCSV.setEnabled(esPrivilegiado || esKardex);
        btnExportarPDF.setEnabled(esPrivilegiado || esKardex);
        revalidate();
        repaint();
    }

    private String obtenerNombreBase() {
        String sel = String.valueOf(cmbTipoReporte.getSelectedItem());
        if (REPORTE_KARDEX.equals(sel)) return "kardex";
        if (REPORTE_REPOSICION.equals(sel)) return "reporte_reposicion";
        if (REPORTE_VALORIZACION.equals(sel)) return "reporte_valorizacion";
        return "inventario_catalogo";
    }

    private void cargarReporteActual() {
        String seleccion = (String) cmbTipoReporte.getSelectedItem();
        if (REPORTE_REPOSICION.equals(seleccion)) {
            cargarReposicion();
        } else if (REPORTE_VALORIZACION.equals(seleccion)) {
            cargarValorizacion();
        } else if (REPORTE_KARDEX.equals(seleccion)) {
            cargarKardex();
        } else {
            cargarCatalogoCompleto();
        }
    }

    private void cargarCatalogoCompleto() {
        modeloTabla.setColumnIdentifiers(new Object[]{
                "Código", "Nombre", "Descripción", "Categoría",
                "Precio ($)", "Existencias", "Mínimo", "Subtotal ($)"
        });
        modeloTabla.setRowCount(0);

        List<Producto> productos = servicio.listarProductos();
        double sumaTotal = 0.0;

        for (Producto p : productos) {
            double subtotal = p.calcularValorTotal();
            sumaTotal += subtotal;
            modeloTabla.addRow(new Object[]{
                    p.getCodigo(),
                    p.getNombre(),
                    p.getDescripcion(),
                    p.getCategoria(),
                    String.format(Locale.US, "%.2f", p.getPrecio()),
                    p.getCantidadDisponible(),
                    p.getStockMinimo(),
                    String.format(Locale.US, "%.2f", subtotal)
            });
        }

        lblResumenInferior.setText(String.format(
                Locale.US,
                "Total productos: %d | Valor Total del Inventario: $%.2f",
                productos.size(), sumaTotal
        ));
    }

    private void cargarReposicion() {
        modeloTabla.setColumnIdentifiers(new Object[]{
                "Código", "Nombre", "Categoría", "Stock Actual", "Mínimo", "Sugerido Pedir"
        });
        modeloTabla.setRowCount(0);

        List<Producto> bajos = servicio.obtenerProductosStockBajoPersonalizado();
        int totalSugerido = 0;

        for (Producto p : bajos) {
            int objetivo = p.getStockMinimo() * 2;
            int sugerido = Math.max(0, objetivo - p.getCantidadDisponible());
            totalSugerido += sugerido;

            modeloTabla.addRow(new Object[]{
                    p.getCodigo(),
                    p.getNombre(),
                    p.getCategoria(),
                    p.getCantidadDisponible(),
                    p.getStockMinimo(),
                    sugerido
            });
        }

        lblResumenInferior.setText(String.format(
                "Productos por reponer: %d | Unidades sugeridas a pedir: %d",
                bajos.size(), totalSugerido
        ));
    }

    private void cargarValorizacion() {
        modeloTabla.setColumnIdentifiers(new Object[]{
                "Código", "Nombre", "Categoría", "Existencias", "Precio ($)", "Subtotal ($)"
        });
        modeloTabla.setRowCount(0);

        List<Producto> productos = servicio.listarProductos();
        double sumaTotal = 0.0;
        int totalUnidades = 0;

        for (Producto p : productos) {
            double subtotal = p.calcularValorTotal();
            sumaTotal += subtotal;
            totalUnidades += p.getCantidadDisponible();

            modeloTabla.addRow(new Object[]{
                    p.getCodigo(),
                    p.getNombre(),
                    p.getCategoria(),
                    p.getCantidadDisponible(),
                    String.format(Locale.US, "%.2f", p.getPrecio()),
                    String.format(Locale.US, "%.2f", subtotal)
            });
        }

        lblResumenInferior.setText(String.format(
                Locale.US,
                "Productos: %d | Unidades totales: %d | Valorización Total: $%.2f",
                productos.size(), totalUnidades, sumaTotal
        ));
    }

    private void cargarKardex() {
        modeloTabla.setColumnIdentifiers(new Object[]{
                "Fecha", "Código", "Producto", "Tipo", "Cantidad", "Stock Ant.", "Stock Act.", "Usuario", "Motivo / Detalle"
        });
        modeloTabla.setRowCount(0);

        String filtroTipo = (String) cmbFiltroTipoMov.getSelectedItem();
        String consulta = (txtFiltroTexto.getText() == null) ? "" : txtFiltroTexto.getText().trim().toLowerCase();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");

        List<Movimiento> movimientos = new ArrayList<>();
        try {
            List<Movimiento> lista = servicio.listarMovimientos();
            if (lista != null) {
                movimientos = lista;
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "No se pudo cargar el Kárdex:\n" + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }

        int mostrados = 0;
        for (Movimiento m : movimientos) {
            Object rawFecha = invocarGetter(m, "getFecha", "getFechaHora");
            String fechaTexto = (rawFecha instanceof Date)
                    ? sdf.format((Date) rawFecha)
                    : (rawFecha != null ? String.valueOf(rawFecha) : "");

            String codigo = valorTexto(invocarGetter(m, "getCodigoProducto", "getCodigo"));
            String producto = valorTexto(invocarGetter(m, "getNombreProducto", "getNombre"));
            String tipoMov = valorTexto(invocarGetter(m, "getTipo", "getTipoMovimiento")).trim().toUpperCase();
            String cantidad = valorTexto(invocarGetter(m, "getCantidad"));
            String stockAnt = valorTexto(invocarGetter(m, "getStockAnterior"));
            String stockAct = valorTexto(invocarGetter(m, "getStockNuevo", "getStockActual", "getNuevoStock"));
            String usuario = valorTexto(invocarGetter(m, "getUsuario"));
            String motivo = valorTexto(invocarGetter(m, "getMotivo", "getDetalle"));

            if (filtroTipo != null && !"TODOS".equalsIgnoreCase(filtroTipo) && !filtroTipo.equalsIgnoreCase(tipoMov)) {
                continue;
            }

            String combinado = (fechaTexto + " " + codigo + " " + producto + " " + tipoMov + " "
                    + cantidad + " " + stockAnt + " " + stockAct + " " + usuario + " " + motivo).toLowerCase();

            if (!consulta.isEmpty() && !combinado.contains(consulta)) {
                continue;
            }

            modeloTabla.addRow(new Object[]{
                    fechaTexto, codigo, producto, tipoMov, cantidad, stockAnt, stockAct, usuario, motivo
            });
            mostrados++;
        }

        lblResumenInferior.setText("Movimientos mostrados en Kárdex: " + mostrados);
    }

    private Object invocarGetter(Object obj, String... nombresMetodo) {
        if (obj == null) return null;
        for (String nombre : nombresMetodo) {
            try {
                Method metodo = obj.getClass().getMethod(nombre);
                return metodo.invoke(obj);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String valorTexto(Object val) {
        return val == null ? "" : String.valueOf(val);
    }
}