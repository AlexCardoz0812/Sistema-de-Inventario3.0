package com.inventario.app.vistas;

import com.inventario.app.modelos.Producto;
import com.inventario.app.modelos.Usuario;
import com.inventario.app.servicio.InventarioService;
import com.inventario.app.utilidades.LicenciaUtil;
import com.inventario.app.utilidades.SeguridadUtil;
import com.inventario.app.utilidades.SesionUsuario;
import com.inventario.app.utilidades.TemaEcosistemaUtil;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class FrmPrincipal extends JFrame {

    private static final String VERSION_APP = "v3.0.0";
    private static final String[] CATEGORIAS_VALIDAS = {
            "Electrónica", "Oficina", "Abarrotes", "Limpieza", "Herramientas"
    };

    private final InventarioService servicio;
    private final String moduloExclusivo;
    private JTable tablaProductos;
    private JButton btnBuscar;
    private JButton btnGestionProductos;
    private JButton btnMovimientosStock;
    private JButton btnReportes;
    private JButton btnImportarCSV;
    private JButton btnCambiarTema;
    private JPanel panelAcciones;
    private JPanel barraTitulo;
    private DefaultTableModel modeloTabla;
    private List<Producto> productosMostrados = new ArrayList<>();
    private JLabel lblValorTotal;
    private JLabel lblEstadoUsuario;
    private JLabel lblTituloBarra;
    private JLabel lblCopyright;
    private JLabel lblAyudaOp;
    private JComboBox<String> cmbFiltroCategoria;
    private Usuario usuarioAutenticado;

    public FrmPrincipal() {
        this(null, null);
    }

    public FrmPrincipal(Usuario usuario) {
        this(usuario, null);
    }

    public FrmPrincipal(Usuario usuario, String moduloExclusivo) {
        this.usuarioAutenticado = usuario;
        this.moduloExclusivo = moduloExclusivo;
        this.servicio = new InventarioService();
        this.servicio.sincronizarSaldoInicialSiVacio();
        configurarVentana();
        aplicarModoExclusivo();
        cargarDatosTabla(servicio.listarProductos());

        if (usuario != null) {
            String userMayus = usuario.getUsername().toUpperCase();
            String rolMayus = usuario.getRol().toUpperCase();
            String sufijoModulo = FrmLogin.MOD_CATALOGO.equals(moduloExclusivo) ? " — CATÁLOGO" : " — " + rolMayus;
            String titulo = "Sistema de Gestión de Inventario" + sufijoModulo;
            setTitle(titulo);
            if (lblTituloBarra != null) {
                lblTituloBarra.setText(titulo);
            }
            lblEstadoUsuario.setText("Operador: " + userMayus);
            aplicarPermisosPorRol();
        }
    }

    private FrmLogin buscarFrmLogin() {
        for (Window w : Window.getWindows()) {
            if (w instanceof FrmLogin login && login.isDisplayable()) {
                return login;
            }
        }
        return null;
    }

    private void aplicarModoExclusivo() {
        if (FrmLogin.MOD_CATALOGO.equals(moduloExclusivo)) {
            for (JComponent comp : new JComponent[]{panelAcciones, btnReportes, btnImportarCSV, btnGestionProductos, btnMovimientosStock}) {
                if (comp != null) {
                    comp.setVisible(false);
                }
            }
            revalidate();
        }
    }

    public Usuario getUsuarioAutenticado() {
        return this.usuarioAutenticado;
    }

    private void sincronizarSesionActiva() {
        if (this.usuarioAutenticado != null) {
            SesionUsuario.iniciarSesion(
                    this.usuarioAutenticado.getUsername().toUpperCase(),
                    this.usuarioAutenticado.getRol()
            );
        }
    }

    private boolean esUsuarioPrivilegiado() {
        if (usuarioAutenticado == null) {
            return false;
        }
        String rol = usuarioAutenticado.getRol();
        return "MASTER".equalsIgnoreCase(rol) || "ADMIN".equalsIgnoreCase(rol);
    }

    private void minimizarVentanaPrincipal() {
        FrmLogin login = buscarFrmLogin();
        if (login != null) {
            login.minimizarVentanaEnLogin(this, getTitle(), null);
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                setShape(null);
            } catch (UnsupportedOperationException ignored) {
            }
            setExtendedState(getExtendedState() | Frame.ICONIFIED);
        });
    }

    private void cerrarVentanaPrincipal() {
        dispose();
        FrmLogin login = buscarFrmLogin();
        if (login != null) {
            login.notificarVentanaCerrada(this);
        }
    }

    private void configurarVentana() {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        setUndecorated(true);
        SeguridadUtil.aplicarIcono(this);
        setTitle("Sistema de Gestión de Inventario");
        setSize(1060, 640);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                actualizarFormaVentana();
            }
        });

        addWindowStateListener(e -> {
            boolean iconificado = (e.getNewState() & Frame.ICONIFIED) != 0;
            if (iconificado) {
                minimizarVentanaPrincipal();
            } else {
                SwingUtilities.invokeLater(() -> {
                    actualizarFormaVentana();
                    revalidate();
                    repaint();
                });
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                FrmLogin login = buscarFrmLogin();
                if (login != null) {
                    login.registrarVentanaAbierta(FrmPrincipal.this, getTitle(), null);
                }
                if (tablaProductos != null) {
                    tablaProductos.requestFocusInWindow();
                    if (tablaProductos.getRowCount() > 0 && tablaProductos.getSelectedRow() == -1) {
                        tablaProductos.setRowSelectionInterval(0, 0);
                    }
                }
                SwingUtilities.invokeLater(() -> verificarYMostrarAlertaStockBajoAutomatica());
            }

            @Override
            public void windowClosed(WindowEvent e) {
                FrmLogin login = buscarFrmLogin();
                if (login != null) {
                    login.notificarVentanaCerrada(FrmPrincipal.this);
                }
            }
        });

        JPanel panelSuperior = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        panelSuperior.setBorder(BorderFactory.createTitledBorder("Búsqueda, Filtros y Utilidades"));

        JLabel lblCategoria = new JLabel("Categoría:");
        lblCategoria.setDisplayedMnemonic(KeyEvent.VK_C);
        lblCategoria.setDisplayedMnemonicIndex(0);
        panelSuperior.add(lblCategoria);

        cmbFiltroCategoria = new JComboBox<>();
        cmbFiltroCategoria.addItem("TODAS");
        for (String cat : CATEGORIAS_VALIDAS) {
            cmbFiltroCategoria.addItem(cat);
        }
        cmbFiltroCategoria.setToolTipText("Filtrar por categoría (Alt+C o Ctrl+K)");
        cmbFiltroCategoria.addActionListener(e -> filtrarPorCategoria());
        lblCategoria.setLabelFor(cmbFiltroCategoria);
        panelSuperior.add(cmbFiltroCategoria);

        btnBuscar = SeguridadUtil.crearBoton3D("Buscar Producto", false, 14);
        btnBuscar.setMnemonic(KeyEvent.VK_B);
        btnBuscar.setDisplayedMnemonicIndex(0);
        btnBuscar.setToolTipText("Buscar producto (Alt+B o Ctrl+F)");
        btnBuscar.addActionListener(e -> buscarProductoPorCodigo());
        panelSuperior.add(btnBuscar);

        btnReportes = SeguridadUtil.crearBoton3D("Reportes y Kárdex", false, 14);
        btnReportes.setMnemonic(KeyEvent.VK_R);
        btnReportes.setDisplayedMnemonicIndex(0);
        btnReportes.setToolTipText("Reportes y Kárdex (Alt+R o Ctrl+Shift+R)");
        btnReportes.addActionListener(e -> abrirReportes());
        panelSuperior.add(btnReportes);

        btnImportarCSV = SeguridadUtil.crearBoton3D("Importar Inventario", false, 14);
        btnImportarCSV.setMnemonic(KeyEvent.VK_I);
        btnImportarCSV.setDisplayedMnemonicIndex(0);
        btnImportarCSV.setToolTipText("Importar inventario CSV (Alt+I o Ctrl+Shift+I — Solo Master/Admin)");
        btnImportarCSV.addActionListener(e -> gestionarImportacionCSV());
        panelSuperior.add(btnImportarCSV);

        JPanel contenedorNorte = new JPanel(new BorderLayout(0, 6));
        barraTitulo = crearBarraTituloPersonalizada();
        contenedorNorte.add(barraTitulo, BorderLayout.NORTH);
        contenedorNorte.add(panelSuperior, BorderLayout.CENTER);
        add(contenedorNorte, BorderLayout.NORTH);

        SeguridadUtil.habilitarMenuSistemaTecladoYMouse(this, barraTitulo, this::cerrarVentanaPrincipal);

        String[] columnas = {
                "Código", "Nombre", "Descripción", "Categoría",
                "Precio ($)", "Existencias", "Mín.", "Total ($)"
        };
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaProductos = new JTable(modeloTabla);
        tablaProductos.setRowHeight(24);
        tablaProductos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaProductos.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tablaProductos.getSelectedRow() != -1 && btnGestionProductos.isVisible()) {
                    abrirDialogoGestionProductos();
                }
            }
        });

        tablaProductos.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "abrirGestionFila");
        tablaProductos.getActionMap().put("abrirGestionFila", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (tablaProductos.getSelectedRow() != -1 && btnGestionProductos.isEnabled() && btnGestionProductos.isVisible()) {
                    abrirDialogoGestionProductos();
                }
            }
        });
        aplicarRenderizadorStockBajo();

        JScrollPane scrollTabla = new JScrollPane(tablaProductos);
        scrollTabla.setBorder(BorderFactory.createTitledBorder(
                "Catálogo de Productos (Resaltado rojo = Existencias <= Mínimo del producto; doble clic o Enter abre gestión)"
        ));
        add(scrollTabla, BorderLayout.CENTER);

        panelAcciones = new JPanel(new GridLayout(3, 1, 10, 12));
        panelAcciones.setPreferredSize(new Dimension(225, 0));
        panelAcciones.setBorder(BorderFactory.createTitledBorder("Operaciones"));

        btnGestionProductos = SeguridadUtil.crearBoton3D("Gestión de Productos", true, 18);
        btnGestionProductos.setMnemonic(KeyEvent.VK_G);
        btnGestionProductos.setDisplayedMnemonicIndex(0);
        btnGestionProductos.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnGestionProductos.setToolTipText("Registrar, modificar o eliminar productos (Alt+G o Ctrl+G)");
        btnGestionProductos.addActionListener(e -> abrirDialogoGestionProductos());
        panelAcciones.add(btnGestionProductos);

        btnMovimientosStock = SeguridadUtil.crearBoton3D("Movimientos de Stock", true, 18);
        btnMovimientosStock.setMnemonic(KeyEvent.VK_O);
        btnMovimientosStock.setDisplayedMnemonicIndex(1);
        btnMovimientosStock.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnMovimientosStock.setToolTipText("Entrada (+) o salida (-) de stock (Alt+O o Ctrl+M)");
        btnMovimientosStock.addActionListener(e -> abrirDialogoMovimientosStock());
        panelAcciones.add(btnMovimientosStock);

        JPanel panelNotaOperaciones = new JPanel(new BorderLayout());
        panelNotaOperaciones.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        lblAyudaOp = new JLabel();
        panelNotaOperaciones.add(lblAyudaOp, BorderLayout.NORTH);
        panelAcciones.add(panelNotaOperaciones);

        SeguridadUtil.habilitarNavegacionFlechas(panelAcciones);
        habilitarFlechasEntreBotones(btnGestionProductos, btnMovimientosStock);
        add(panelAcciones, BorderLayout.EAST);

        configurarAtajosTecladoGlobales();

        JPanel panelInferior = new JPanel(new BorderLayout(15, 0));
        panelInferior.setBorder(BorderFactory.createEmptyBorder(6, 15, 6, 15));

        lblEstadoUsuario = new JLabel("Operador: INVITADO");
        lblEstadoUsuario.setFont(new Font("SansSerif", Font.PLAIN, 12));
        panelInferior.add(lblEstadoUsuario, BorderLayout.WEST);

        lblCopyright = new JLabel("", SwingConstants.CENTER);
        lblCopyright.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblCopyright.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblCopyright.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                mostrarAcercaDe();
            }
        });
        panelInferior.add(lblCopyright, BorderLayout.CENTER);

        lblValorTotal = new JLabel("Valor Total del Inventario: $0.00");
        lblValorTotal.setFont(new Font("SansSerif", Font.BOLD, 14));
        panelInferior.add(lblValorTotal, BorderLayout.EAST);

        add(panelInferior, BorderLayout.SOUTH);

        TemaEcosistemaUtil.vincularVentana(this, this::aplicarTemaPrincipal);
        actualizarFormaVentana();
    }

    private void habilitarFlechasEntreBotones(JButton... botones) {
        if (botones == null || botones.length == 0) {
            return;
        }
        for (int i = 0; i < botones.length; i++) {
            final int idx = i;
            JButton actual = botones[i];
            actual.setFocusable(true);
            actual.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    int code = e.getKeyCode();
                    int pasoDir = (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_DOWN) ? 1
                            : (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_UP) ? -1 : 0;
                    if (pasoDir == 0) {
                        return;
                    }
                    for (int paso = 1; paso <= botones.length; paso++) {
                        int targetIdx = (idx + paso * pasoDir) % botones.length;
                        if (targetIdx < 0) {
                            targetIdx += botones.length;
                        }
                        JButton cand = botones[targetIdx];
                        if (cand.isEnabled() && cand.isVisible()) {
                            cand.requestFocusInWindow();
                            e.consume();
                            return;
                        }
                    }
                }
            });
        }
    }

    private void actualizarFormaVentana() {
        try {
            if ((getExtendedState() & Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH) {
                setShape(null);
            } else {
                setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 18, 18));
            }
        } catch (UnsupportedOperationException ignored) {
        }
    }

    private void aplicarTemaPrincipal() {
        boolean oscuro = TemaEcosistemaUtil.isModoOscuro();

        getRootPane().setBorder(BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1));
        TemaEcosistemaUtil.aplicarTemaVentana(this);

        barraTitulo.setBackground(TemaEcosistemaUtil.fondoBarraTitulo());
        barraTitulo.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, TemaEcosistemaUtil.bordeSutil()));
        lblTituloBarra.setForeground(TemaEcosistemaUtil.textoBarraTitulo());
        barraTitulo.repaint();

        btnCambiarTema.setText(oscuro ? "Modo Claro" : "Modo Oscuro");
        btnCambiarTema.repaint();

        tablaProductos.setSelectionBackground(TemaEcosistemaUtil.acentoPrimario());
        tablaProductos.setSelectionForeground(Color.WHITE);
        tablaProductos.repaint();

        for (JButton b : new JButton[]{btnBuscar, btnReportes, btnImportarCSV, btnGestionProductos, btnMovimientosStock}) {
            if (b != null) {
                b.repaint();
            }
        }

        String colorHex = oscuro ? "#9ca3af" : "#4b5563";
        lblAyudaOp.setText(
                "<html><body style='color:" + colorHex + "; font-size:11px;'>"
                        + "<b>Ventanas de operación:</b><br>"
                        + "• Gestión: Alta, edición o baja<br>"
                        + "• Movimientos: Entrada o salida<br><br>"
                        + "<b>Atajos:</b> Ctrl+F, Ctrl+G, Ctrl+M, Ctrl+T"
                        + "</body></html>"
        );

        lblEstadoUsuario.setForeground(TemaEcosistemaUtil.textoSecundario());
        lblValorTotal.setForeground(TemaEcosistemaUtil.textoPrincipal());
        actualizarTextoPieLicencia();
    }

    private void configurarAtajosTecladoGlobales() {
        InputMap inputMap = this.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = this.getRootPane().getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cerrarVentanaEsc");
        actionMap.put("cerrarVentanaEsc", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    cerrarVentanaPrincipal();
                }
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaAtajo");
        actionMap.put("alternarTemaAtajo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    TemaEcosistemaUtil.alternarTema();
                }
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "abrirBuscadorAtajo");
        actionMap.put("abrirBuscadorAtajo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && btnBuscar != null && btnBuscar.isEnabled()) {
                    buscarProductoPorCodigo();
                }
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_K, InputEvent.CTRL_DOWN_MASK), "enfocarCategoriaAtajo");
        actionMap.put("enfocarCategoriaAtajo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && cmbFiltroCategoria != null && cmbFiltroCategoria.isEnabled()) {
                    cmbFiltroCategoria.requestFocusInWindow();
                    cmbFiltroCategoria.showPopup();
                }
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_G, InputEvent.CTRL_DOWN_MASK), "abrirGestionAtajo");
        actionMap.put("abrirGestionAtajo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && btnGestionProductos != null && btnGestionProductos.isEnabled() && btnGestionProductos.isVisible()) {
                    abrirDialogoGestionProductos();
                }
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_M, InputEvent.CTRL_DOWN_MASK), "abrirMovimientosAtajo");
        actionMap.put("abrirMovimientosAtajo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && btnMovimientosStock != null && btnMovimientosStock.isEnabled() && btnMovimientosStock.isVisible()) {
                    abrirDialogoMovimientosStock();
                }
            }
        });

        inputMap.put(
                KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
                "abrirReportesAtajo"
        );
        actionMap.put("abrirReportesAtajo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && btnReportes != null && btnReportes.isEnabled() && btnReportes.isVisible()) {
                    abrirReportes();
                }
            }
        });

        inputMap.put(
                KeyStroke.getKeyStroke(KeyEvent.VK_I, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
                "abrirImportarCsvAtajo"
        );
        actionMap.put("abrirImportarCsvAtajo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && btnImportarCSV != null && btnImportarCSV.isEnabled() && btnImportarCSV.isVisible()) {
                    gestionarImportacionCSV();
                }
            }
        });
    }

    private String obtenerCodigoFilaSeleccionadaSilencioso() {
        int fila = tablaProductos.getSelectedRow();
        return (fila != -1) ? String.valueOf(modeloTabla.getValueAt(fila, 0)) : null;
    }

    private void abrirDialogoGestionProductos() {
        sincronizarSesionActiva();
        DlgGestionProductos dlg = new DlgGestionProductos(
                this,
                this.servicio,
                esUsuarioPrivilegiado(),
                obtenerCodigoFilaSeleccionadaSilencioso()
        );
        dlg.setModal(false);
        FrmLogin login = buscarFrmLogin();
        if (login != null) {
            login.registrarVentanaAbierta(dlg, dlg.getTitle(), null);
        }
        dlg.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                refrescarCatalogo();
                if (dlg.getCodigoAfectado() != null) {
                    ubicarProductoEnTabla(dlg.getCodigoAfectado());
                }
                if (login != null) {
                    login.notificarVentanaCerrada(dlg);
                }
                SwingUtilities.invokeLater(() -> tablaProductos.requestFocusInWindow());
            }
        });
        dlg.setVisible(true);
    }

    private void abrirDialogoMovimientosStock() {
        sincronizarSesionActiva();
        DlgMovimientosStock dlg = new DlgMovimientosStock(
                this,
                this.servicio,
                obtenerCodigoFilaSeleccionadaSilencioso()
        );
        dlg.setModal(false);
        FrmLogin login = buscarFrmLogin();
        if (login != null) {
            login.registrarVentanaAbierta(dlg, dlg.getTitle(), null);
        }
        dlg.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                refrescarCatalogo();
                if (dlg.getCodigoMovido() != null) {
                    ubicarProductoEnTabla(dlg.getCodigoMovido());
                }
                if (login != null) {
                    login.notificarVentanaCerrada(dlg);
                }
                SwingUtilities.invokeLater(() -> tablaProductos.requestFocusInWindow());
            }
        });
        dlg.setVisible(true);
    }

    private void actualizarTextoPieLicencia() {
        LicenciaUtil.ResultadoVerificacion lic = LicenciaUtil.verificarEstado();
        boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
        if (lic.getEstado() == LicenciaUtil.EstadoLicencia.PRUEBA_VIGENTE) {
            lblCopyright.setText(VERSION_APP + " | Prueba: " + lic.getDiasRestantes() + " días restantes (Clic para Activar) | © 2026 Alex Software");
            lblCopyright.setForeground(oscuro ? new Color(96, 165, 250) : new Color(29, 78, 216));
            lblCopyright.setToolTipText("Versión de prueba activa. Haz clic para ingresar tu llave comercial.");
        } else {
            lblCopyright.setText(VERSION_APP + " | © 2026 Alex Software. Todos los derechos reservados.");
            lblCopyright.setForeground(TemaEcosistemaUtil.textoSecundario());
            lblCopyright.setToolTipText("Licencia Comercial Activada — Haz clic para ver detalles");
        }
    }

    private void aplicarRenderizadorStockBajo() {
        tablaProductos.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                          boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                Producto prodFila = (row >= 0 && row < productosMostrados.size()) ? productosMostrados.get(row) : null;
                boolean esBajo = prodFila != null && prodFila.isStockBajo();
                int stock = prodFila != null ? prodFila.getCantidadDisponible() : 1;

                if (isSelected) {
                    c.setBackground(table.getSelectionBackground());
                    c.setForeground(table.getSelectionForeground());
                } else if (esBajo) {
                    boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
                    c.setBackground(oscuro ? new Color(74, 28, 34) : new Color(254, 226, 226));
                    c.setForeground(oscuro ? new Color(252, 165, 165) : new Color(153, 27, 27));
                } else {
                    c.setBackground(table.getBackground());
                    c.setForeground(table.getForeground());
                }
                c.setFont(c.getFont().deriveFont(stock == 0 ? Font.BOLD : Font.PLAIN));
                return c;
            }
        });
    }

    private void gestionarImportacionCSV() {
        if (!esUsuarioPrivilegiado()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Acceso denegado: Solo usuarios MASTER o ADMIN pueden importar inventarios.",
                    "Seguridad",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        final int[] eleccion = {2};

        JDialog dlgOpciones = new JDialog(this, "Importar Inventario desde Archivo", true);
        dlgOpciones.setSize(580, 300);
        dlgOpciones.setMinimumSize(new Dimension(540, 280));
        dlgOpciones.setLocationRelativeTo(this);
        dlgOpciones.setLayout(new BorderLayout(10, 10));
        SeguridadUtil.vincularCierreConEsc(dlgOpciones, dlgOpciones.getRootPane());

        JPanel panelCentro = new JPanel(new BorderLayout(14, 0));
        panelCentro.setBorder(BorderFactory.createEmptyBorder(14, 18, 6, 18));

        JLabel lblIcono = new JLabel(UIManager.getIcon("OptionPane.questionIcon"));
        lblIcono.setVerticalAlignment(SwingConstants.TOP);
        panelCentro.add(lblIcono, BorderLayout.WEST);

        JLabel lblTexto = new JLabel(
                "<html><body style='font-family: Segoe UI, sans-serif; font-size: 12px;'>"
                        + "<b>Importación Masiva de Inventario (CSV)</b><br><br>"
                        + "El archivo debe contener las columnas:<br>"
                        + "<code>Codigo ; Nombre ; Descripcion ; Categoria ; Precio ; Existencias ; [StockMinimo]</code><br><br>"
                        + "<b>¿Qué desea hacer?</b>"
                        + "</body></html>"
        );
        panelCentro.add(lblTexto, BorderLayout.CENTER);
        dlgOpciones.add(panelCentro, BorderLayout.CENTER);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        panelBotones.setBorder(BorderFactory.createEmptyBorder(0, 14, 6, 14));

        JButton btnSeleccionarCsv = SeguridadUtil.crearBoton3D("Seleccionar archivo CSV", true, 14);
        btnSeleccionarCsv.setPreferredSize(new Dimension(186, 36));
        btnSeleccionarCsv.setMnemonic(KeyEvent.VK_S);
        btnSeleccionarCsv.setDisplayedMnemonicIndex(0);
        btnSeleccionarCsv.addActionListener(e -> {
            eleccion[0] = 0;
            dlgOpciones.dispose();
        });

        JButton btnPlantillaCsv = SeguridadUtil.crearBoton3D("Descargar Plantilla CSV", false, 14);
        btnPlantillaCsv.setPreferredSize(new Dimension(186, 36));
        btnPlantillaCsv.setMnemonic(KeyEvent.VK_D);
        btnPlantillaCsv.setDisplayedMnemonicIndex(0);
        btnPlantillaCsv.addActionListener(e -> {
            eleccion[0] = 1;
            dlgOpciones.dispose();
        });

        JButton btnCancelarOpc = SeguridadUtil.crearBoton3D("Cancelar", false, 14);
        btnCancelarOpc.setPreferredSize(new Dimension(112, 36));
        btnCancelarOpc.setMnemonic(KeyEvent.VK_C);
        btnCancelarOpc.setDisplayedMnemonicIndex(0);
        btnCancelarOpc.addActionListener(e -> {
            eleccion[0] = 2;
            dlgOpciones.dispose();
        });

        panelBotones.add(btnSeleccionarCsv);
        panelBotones.add(btnPlantillaCsv);
        panelBotones.add(btnCancelarOpc);
        SeguridadUtil.habilitarNavegacionFlechas(panelBotones);
        habilitarFlechasEntreBotones(btnSeleccionarCsv, btnPlantillaCsv, btnCancelarOpc);
        dlgOpciones.add(panelBotones, BorderLayout.SOUTH);

        TemaEcosistemaUtil.vincularVentana(dlgOpciones, () -> {
            TemaEcosistemaUtil.aplicarTemaVentana(dlgOpciones);
            lblTexto.setForeground(TemaEcosistemaUtil.textoPrincipal());
            btnSeleccionarCsv.repaint();
            btnPlantillaCsv.repaint();
            btnCancelarOpc.repaint();
        });
        SeguridadUtil.aplicarBarraTitulo3D(dlgOpciones, dlgOpciones.getTitle(), dlgOpciones::dispose);

        dlgOpciones.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                SwingUtilities.invokeLater(btnSeleccionarCsv::requestFocusInWindow);
            }
        });

        dlgOpciones.setVisible(true);

        if (eleccion[0] == 1) {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Guardar Plantilla de Inventario");
            chooser.setSelectedFile(new File("plantilla_inventario.csv"));
            chooser.setFileFilter(new FileNameExtensionFilter("Archivos CSV (*.csv)", "csv"));

            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File archivoDestino = chooser.getSelectedFile();
                if (!archivoDestino.getName().toLowerCase().endsWith(".csv")) {
                    archivoDestino = new File(archivoDestino.getAbsolutePath() + ".csv");
                }
                try {
                    servicio.generarPlantillaCSV(archivoDestino);
                    JOptionPane.showMessageDialog(
                            this,
                            "Plantilla guardada en:\n" + archivoDestino.getAbsolutePath(),
                            "Plantilla Generada",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            this,
                            "No se pudo guardar la plantilla:\n" + ex.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        } else if (eleccion[0] == 0) {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Seleccionar Archivo CSV de Productos");
            chooser.setFileFilter(new FileNameExtensionFilter("Archivos CSV (*.csv)", "csv"));

            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File archivoOrigen = chooser.getSelectedFile();
                try {
                    sincronizarSesionActiva();
                    InventarioService.ResultadoImportacion res = servicio.importarDesdeCSV(archivoOrigen);
                    refrescarCatalogo();

                    StringBuilder resumen = new StringBuilder();
                    resumen.append("Proceso de importación finalizado.\n\n");
                    resumen.append("• Productos importados: ").append(res.getImportados()).append("\n");
                    resumen.append("• Filas omitidas / con error: ").append(res.getOmitidos()).append("\n");

                    if (!res.getDetallesErrores().isEmpty()) {
                        resumen.append("\nDetalle de filas omitidas (primeras 10):\n");
                        int limite = Math.min(10, res.getDetallesErrores().size());
                        for (int i = 0; i < limite; i++) {
                            resumen.append(" - ").append(res.getDetallesErrores().get(i)).append("\n");
                        }
                    }

                    JOptionPane.showMessageDialog(
                            this,
                            resumen.toString(),
                            "Resultado de Importación",
                            res.getOmitidos() > 0 ? JOptionPane.WARNING_MESSAGE : JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            this,
                            "Error al importar el archivo:\n" + ex.getMessage(),
                            "Error de Importación",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        }
    }

    private JPanel crearBarraTituloPersonalizada() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.putClientProperty("noTema", Boolean.TRUE);
        barra.setPreferredSize(new Dimension(0, 38));

        JPanel panelIzquierdo = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 9));
        panelIzquierdo.setOpaque(false);

        Image iconoBase = SeguridadUtil.obtenerIconoAplicacion();
        if (iconoBase != null) {
            panelIzquierdo.add(new JLabel(new ImageIcon(iconoBase.getScaledInstance(18, 18, Image.SCALE_SMOOTH))));
        }

        lblTituloBarra = new JLabel("Sistema de Gestión de Inventario");
        lblTituloBarra.setFont(new Font("Segoe UI", Font.BOLD, 12));
        panelIzquierdo.add(lblTituloBarra);
        barra.add(panelIzquierdo, BorderLayout.WEST);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        panelBotones.setOpaque(false);

        final float[] elevTema = {0f};
        final boolean[] hoverTema = {false};
        btnCambiarTema = new JButton("Modo Claro") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

                int w = getWidth();
                int h = getHeight();
                boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
                boolean presionado = getModel().isArmed() && getModel().isPressed();
                boolean enfocado = isFocusOwner();
                float factor = Math.max(elevTema[0], enfocado ? 0.85f : 0f);

                Color cTop = oscuro
                        ? SeguridadUtil.mezclarColor(new Color(38, 49, 66), new Color(56, 72, 96), factor)
                        : SeguridadUtil.mezclarColor(new Color(226, 232, 240), new Color(248, 250, 252), factor);
                Color cBot = oscuro ? new Color(18, 25, 36) : new Color(203, 213, 225);

                int offY = presionado ? 2 : Math.round(1f * (1f - factor));
                int altoCuerpo = h - 3;

                if (!presionado) {
                    g2.setColor(new Color(0, 0, 0, 45 + Math.round(35f * factor)));
                    g2.fillRoundRect(1, offY + 2, w - 2, altoCuerpo, 20, 20);
                }

                g2.setPaint(new GradientPaint(0, offY, cTop, 0, offY + altoCuerpo, cBot));
                g2.fillRoundRect(1, offY, w - 2, altoCuerpo, 20, 20);

                g2.setColor(new Color(255, 255, 255, enfocado ? 200 : (oscuro ? 50 : 140)));
                g2.drawRoundRect(1, offY, w - 3, altoCuerpo - 1, 20, 20);

                String etiqueta = oscuro ? "Modo Claro" : "Modo Oscuro";
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int tamIcono = 13;
                int espacio = 6;
                int anchoTotal = tamIcono + espacio + fm.stringWidth(etiqueta);
                int startX = (w - anchoTotal) / 2;
                int centerY = offY + (altoCuerpo / 2);
                int ix = startX + (tamIcono / 2);
                int iy = centerY;

                if (oscuro) {
                    g2.setColor(new Color(251, 191, 36));
                    g2.fillOval(ix - 3, iy - 3, 7, 7);
                    g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    for (int i = 0; i < 8; i++) {
                        double ang = i * Math.PI / 4.0;
                        g2.drawLine(
                                ix + (int) Math.round(Math.cos(ang) * 5.0),
                                iy + (int) Math.round(Math.sin(ang) * 5.0),
                                ix + (int) Math.round(Math.cos(ang) * 6.8),
                                iy + (int) Math.round(Math.sin(ang) * 6.8)
                        );
                    }
                } else {
                    g2.setColor(new Color(37, 99, 235));
                    g2.fillOval(ix - 5, iy - 5, 10, 10);
                    g2.setColor(SeguridadUtil.mezclarColor(cTop, cBot, 0.5f));
                    g2.fillOval(ix - 2, iy - 6, 9, 9);
                }

                g2.setColor(oscuro ? Color.WHITE : new Color(15, 23, 42));
                g2.drawString(etiqueta, startX + tamIcono + espacio, offY + ((altoCuerpo - fm.getHeight()) / 2) + fm.getAscent());
                g2.dispose();
            }
        };

        Timer animTema = new Timer(15, e -> {
            if (hoverTema[0] && elevTema[0] < 1f) {
                elevTema[0] = Math.min(1f, elevTema[0] + 0.18f);
                btnCambiarTema.repaint();
            } else if (!hoverTema[0] && elevTema[0] > 0f) {
                elevTema[0] = Math.max(0f, elevTema[0] - 0.18f);
                btnCambiarTema.repaint();
            } else {
                ((Timer) e.getSource()).stop();
            }
        });
        btnCambiarTema.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hoverTema[0] = true;
                animTema.start();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverTema[0] = false;
                animTema.start();
            }
        });
        btnCambiarTema.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                btnCambiarTema.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                btnCambiarTema.repaint();
            }
        });
        btnCambiarTema.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "pressed");
        btnCambiarTema.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0, true), "released");

        btnCambiarTema.setPreferredSize(new Dimension(122, 30));
        btnCambiarTema.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnCambiarTema.setMargin(new Insets(0, 0, 0, 0));
        btnCambiarTema.setFocusPainted(false);
        btnCambiarTema.setBorderPainted(false);
        btnCambiarTema.setContentAreaFilled(false);
        btnCambiarTema.setOpaque(false);
        btnCambiarTema.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCambiarTema.setToolTipText("Cambiar colores de todo el ecosistema (Ctrl+T)");
        btnCambiarTema.addActionListener(e -> TemaEcosistemaUtil.alternarTema());
        panelBotones.add(btnCambiarTema);

        JButton btnMin = crearBotonControl("MIN", "Minimizar en acceso principal");
        btnMin.addActionListener(e -> minimizarVentanaPrincipal());

        JButton btnMax = crearBotonControl("MAX", "Maximizar / Restaurar");
        btnMax.addActionListener(e -> {
            if ((getExtendedState() & Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH) {
                setExtendedState(Frame.NORMAL);
            } else {
                setMaximizedBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
                setExtendedState(Frame.MAXIMIZED_BOTH);
            }
            actualizarFormaVentana();
        });

        JButton btnCerrar = crearBotonControl("CLOSE", "Cerrar ventana");
        btnCerrar.addActionListener(e -> cerrarVentanaPrincipal());

        panelBotones.add(btnMin);
        panelBotones.add(btnMax);
        panelBotones.add(btnCerrar);
        barra.add(panelBotones, BorderLayout.EAST);

        final Point[] puntoInicial = {null};
        barra.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                puntoInicial[0] = e.getPoint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    btnMax.doClick();
                }
            }
        });
        barra.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (puntoInicial[0] != null && (getExtendedState() & Frame.MAXIMIZED_BOTH) != Frame.MAXIMIZED_BOTH) {
                    Point ubicacionActual = getLocation();
                    setLocation(
                            ubicacionActual.x + e.getX() - puntoInicial[0].x,
                            ubicacionActual.y + e.getY() - puntoInicial[0].y
                    );
                }
            }
        });

        return barra;
    }

    private JButton crearBotonControl(String tipo, String tooltip) {
        final float[] progreso = {0f};
        final boolean[] encima = {false};

        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

                int w = getWidth();
                int h = getHeight();
                boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
                boolean presionado = getModel().isArmed() && getModel().isPressed();
                boolean enfocado = isFocusOwner();
                float factor = Math.max(progreso[0], enfocado ? 0.85f : 0f);

                Color colorBase = "MIN".equals(tipo) ? new Color(245, 158, 11)
                        : "MAX".equals(tipo) ? new Color(16, 185, 129)
                        : new Color(239, 68, 68);
                Color colorHover = "MIN".equals(tipo) ? new Color(251, 191, 36)
                        : "MAX".equals(tipo) ? new Color(52, 211, 153)
                        : new Color(220, 38, 38);

                Color cuerpo = SeguridadUtil.mezclarColor(colorBase, colorHover, factor);
                int offsetY = presionado ? 2 : Math.round(1f * (1f - factor));
                int diametro = Math.min(w, h) - 4;
                int xPill = (w - diametro) / 2;
                int yPill = ((h - diametro) / 2) + offsetY - 1;

                if (!presionado) {
                    g2.setColor(new Color(0, 0, 0, (oscuro ? 80 : 95) + Math.round(40f * factor)));
                    g2.fillOval(xPill, yPill + 2, diametro, diametro);
                }

                g2.setPaint(new GradientPaint(
                        xPill, yPill, SeguridadUtil.aclararColor(cuerpo, 28 + Math.round(12f * factor)),
                        xPill, yPill + diametro, SeguridadUtil.oscurecerColor(cuerpo, 28)
                ));
                g2.fillOval(xPill, yPill, diametro, diametro);

                g2.setColor(new Color(255, 255, 255, enfocado ? 225 : (presionado ? 40 : (100 + Math.round(60f * factor)))));
                if (enfocado) {
                    g2.setStroke(new BasicStroke(1.8f));
                }
                g2.drawOval(xPill, yPill, diametro - 1, diametro - 1);

                g2.setColor("MIN".equals(tipo) ? new Color(31, 41, 55) : Color.WHITE);
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = w / 2;
                int cy = yPill + (diametro / 2);

                if ("MIN".equals(tipo)) {
                    g2.drawLine(cx - 4, cy, cx + 4, cy);
                } else if ("MAX".equals(tipo)) {
                    g2.drawRect(cx - 4, cy - 4, 8, 8);
                } else {
                    g2.drawLine(cx - 4, cy - 4, cx + 4, cy + 4);
                    g2.drawLine(cx + 4, cy - 4, cx - 4, cy + 4);
                }
                g2.dispose();
            }
        };

        btn.setPreferredSize(new Dimension(30, 30));
        btn.setMargin(new Insets(0, 0, 0, 0));
        btn.setToolTipText(tooltip);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        Timer animador = new Timer(15, e -> {
            if (encima[0] && progreso[0] < 1f) {
                progreso[0] = Math.min(1f, progreso[0] + 0.16f);
                btn.repaint();
            } else if (!encima[0] && progreso[0] > 0f) {
                progreso[0] = Math.max(0f, progreso[0] - 0.16f);
                btn.repaint();
            } else {
                ((Timer) e.getSource()).stop();
            }
        });

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                encima[0] = true;
                animador.start();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                encima[0] = false;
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

        return btn;
    }

    private void mostrarAcercaDe() {
        LicenciaUtil.ResultadoVerificacion lic = LicenciaUtil.verificarEstado();
        boolean esTrial = lic.getEstado() == LicenciaUtil.EstadoLicencia.PRUEBA_VIGENTE;

        String estadoTexto = esTrial
                ? "<span style='color:#1d4ed8;'><b>Versión de Prueba (" + lic.getDiasRestantes() + " días restantes)</b></span>"
                : "<span style='color:#15803d;'><b>Licencia Comercial Activada (Permanente)</b></span>";

        String mensaje = "<html><body style='width: 340px; font-family: Segoe UI, sans-serif;'>"
                + "<h2 style='margin-bottom: 4px;'>Sistema de Gestión de Inventario</h2>"
                + "<p style='margin-top: 0; color: #555;'><b>" + VERSION_APP + "</b> — " + estadoTexto + "</p>"
                + "<hr>"
                + "<p><b>ID de Equipo:</b> <code>" + lic.getHardwareId() + "</code></p>"
                + "<p><b>Copyright © 2026 Alex Software.</b><br>Todos los derechos reservados.</p>"
                + "</body></html>";

        if (esTrial) {
            Object[] opciones = {"Activar Licencia", "Cerrar"};
            int resp = JOptionPane.showOptionDialog(
                    this, mensaje, "Acerca de Sistema de Inventario " + VERSION_APP,
                    JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE, null, opciones, opciones[0]
            );
            if (resp == 0) {
                DlgActivacionLicencia dlg = new DlgActivacionLicencia(this, lic, false);
                dlg.setVisible(true);
                if (dlg.isActivadoExitosamente()) {
                    actualizarTextoPieLicencia();
                }
            }
        } else {
            JOptionPane.showMessageDialog(
                    this, mensaje, "Acerca de Sistema de Inventario " + VERSION_APP, JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    private void aplicarPermisosPorRol() {
        if (usuarioAutenticado == null) {
            return;
        }
        String rol = usuarioAutenticado.getRol().toUpperCase();
        boolean esPrivilegiado = "MASTER".equals(rol) || "ADMIN".equals(rol);
        boolean puedeOperar = esPrivilegiado || "OPERADOR".equals(rol);

        btnGestionProductos.setEnabled(puedeOperar);
        btnMovimientosStock.setEnabled(puedeOperar);
        btnReportes.setEnabled(puedeOperar);
        btnImportarCSV.setEnabled(esPrivilegiado);
    }

    private void cargarDatosTabla(List<Producto> lista) {
        this.productosMostrados = (lista != null) ? new ArrayList<>(lista) : new ArrayList<>();
        modeloTabla.setRowCount(0);
        for (Producto p : this.productosMostrados) {
            modeloTabla.addRow(new Object[]{
                    p.getCodigo(), p.getNombre(), p.getDescripcion(), p.getCategoria(),
                    String.format("%.2f", p.getPrecio()), p.getCantidadDisponible(),
                    p.getStockMinimo(), String.format("%.2f", p.calcularValorTotal())
            });
        }
        tablaProductos.repaint();
        actualizarTotalInventario();
    }

    private void refrescarCatalogo() {
        cmbFiltroCategoria.setSelectedItem("TODAS");
        cargarDatosTabla(servicio.listarProductos());
    }

    private void actualizarTotalInventario() {
        lblValorTotal.setText(String.format("Valor Total del Inventario: $%.2f", servicio.calcularValorTotalInventario()));
    }

    private void abrirReportes() {
        if (usuarioAutenticado != null && "CONSULTA".equalsIgnoreCase(usuarioAutenticado.getRol())) {
            JOptionPane.showMessageDialog(this, "Acceso denegado: El rol CONSULTA no tiene permisos para consultar reportes o Kárdex.", "Seguridad", JOptionPane.WARNING_MESSAGE);
            return;
        }
        sincronizarSesionActiva();
        DlgReportes dlg = new DlgReportes(this, this.servicio, esUsuarioPrivilegiado());
        dlg.setModal(false);
        FrmLogin login = buscarFrmLogin();
        if (login != null) {
            login.registrarVentanaAbierta(dlg, dlg.getTitle(), null);
        }
        dlg.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (login != null) {
                    login.notificarVentanaCerrada(dlg);
                }
                SwingUtilities.invokeLater(() -> tablaProductos.requestFocusInWindow());
            }
        });
        dlg.setVisible(true);
    }

    private void filtrarPorCategoria() {
        cargarDatosTabla(servicio.filtrarPorCategoria((String) cmbFiltroCategoria.getSelectedItem()));
    }

    private void buscarProductoPorCodigo() {
        DlgBusquedaProductos dlg = new DlgBusquedaProductos(this, servicio.listarProductos());
        dlg.setModal(false);
        FrmLogin login = buscarFrmLogin();
        if (login != null) {
            login.registrarVentanaAbierta(dlg, dlg.getTitle(), null);
        }
        dlg.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                String codigoElegido = dlg.getCodigoSeleccionado();
                if (codigoElegido != null) {
                    ubicarProductoEnTabla(codigoElegido);
                }
                if (login != null) {
                    login.notificarVentanaCerrada(dlg);
                }
                SwingUtilities.invokeLater(() -> tablaProductos.requestFocusInWindow());
            }
        });
        dlg.setVisible(true);
    }

    private void ubicarProductoEnTabla(String codigoElegido) {
        if (codigoElegido == null) {
            return;
        }
        cmbFiltroCategoria.setSelectedItem("TODAS");
        for (int i = 0; i < modeloTabla.getRowCount(); i++) {
            if (codigoElegido.equalsIgnoreCase(String.valueOf(modeloTabla.getValueAt(i, 0)))) {
                tablaProductos.setRowSelectionInterval(i, i);
                tablaProductos.scrollRectToVisible(tablaProductos.getCellRect(i, 0, true));
                break;
            }
        }
    }

    private void verificarYMostrarAlertaStockBajoAutomatica() {
        List<Producto> bajos = servicio.listarProductos().stream()
                .filter(Producto::isStockBajo)
                .toList();
        if (bajos.isEmpty()) {
            return;
        }

        int limiteVista = Math.min(50, bajos.size());
        JDialog dialogoAlerta = new JDialog(this, "Aviso Automático: Productos con Stock Bajo", true);
        SeguridadUtil.aplicarIcono(dialogoAlerta);
        dialogoAlerta.setSize(680, 410);
        dialogoAlerta.setMinimumSize(new Dimension(620, 380));
        dialogoAlerta.setLocationRelativeTo(this);
        dialogoAlerta.setLayout(new BorderLayout(10, 10));
        SeguridadUtil.vincularCierreConEsc(dialogoAlerta, dialogoAlerta.getRootPane());

        JPanel panelEncabezado = new JPanel(new BorderLayout());
        panelEncabezado.setBorder(BorderFactory.createEmptyBorder(8, 12, 0, 12));
        JLabel lblInfo = new JLabel(String.format(
                "Atención: Se detectaron %d producto(s) por debajo o en su umbral mínimo:", bajos.size()
        ));
        lblInfo.setFont(new Font("SansSerif", Font.BOLD, 13));
        panelEncabezado.add(lblInfo, BorderLayout.CENTER);
        dialogoAlerta.add(panelEncabezado, BorderLayout.NORTH);

        String[] columnas = {"Código", "Nombre", "Categoría", "Stock Actual", "Mínimo"};
        DefaultTableModel modeloBajos = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        for (int i = 0; i < limiteVista; i++) {
            Producto p = bajos.get(i);
            modeloBajos.addRow(new Object[]{
                    p.getCodigo(), p.getNombre(), p.getCategoria(), p.getCantidadDisponible(), p.getStockMinimo()
            });
        }
        JTable tablaBajos = new JTable(modeloBajos);
        tablaBajos.setRowHeight(24);
        tablaBajos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        if (tablaBajos.getRowCount() > 0) {
            tablaBajos.setRowSelectionInterval(0, 0);
        }

        tablaBajos.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                          boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                int stockActual = 1;
                try {
                    Object valStock = table.getModel().getValueAt(row, 3);
                    if (valStock != null) {
                        stockActual = Integer.parseInt(valStock.toString().trim());
                    }
                } catch (NumberFormatException ignored) {
                }

                if (isSelected) {
                    c.setBackground(table.getSelectionBackground());
                    c.setForeground(table.getSelectionForeground());
                } else {
                    boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
                    c.setBackground(oscuro ? new Color(74, 28, 34) : new Color(254, 226, 226));
                    c.setForeground(oscuro ? new Color(252, 165, 165) : new Color(153, 27, 27));
                }
                c.setFont(c.getFont().deriveFont(stockActual == 0 ? Font.BOLD : Font.PLAIN));
                return c;
            }
        });

        Runnable ubicarSeleccion = () -> {
            int fila = tablaBajos.getSelectedRow();
            if (fila != -1) {
                String cod = String.valueOf(modeloBajos.getValueAt(fila, 0));
                dialogoAlerta.dispose();
                ubicarProductoEnTabla(cod);
            }
        };

        tablaBajos.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tablaBajos.getSelectedRow() != -1) {
                    ubicarSeleccion.run();
                }
            }
        });
        tablaBajos.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "ubicarConEnter");
        tablaBajos.getActionMap().put("ubicarConEnter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ubicarSeleccion.run();
            }
        });
        dialogoAlerta.add(new JScrollPane(tablaBajos), BorderLayout.CENTER);

        JPanel panelBoton = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        JButton btnUbicar = SeguridadUtil.crearBoton3D("Ubicar en Catálogo", true, 14);
        btnUbicar.setMnemonic(KeyEvent.VK_U);
        btnUbicar.setDisplayedMnemonicIndex(0);
        btnUbicar.addActionListener(e -> {
            if (tablaBajos.getSelectedRow() == -1) {
                JOptionPane.showMessageDialog(dialogoAlerta, "Seleccione un producto de la lista.", "Aviso", JOptionPane.WARNING_MESSAGE);
                return;
            }
            ubicarSeleccion.run();
        });
        panelBoton.add(btnUbicar);

        JButton btnCerrar = SeguridadUtil.crearBoton3D("Entendido", false, 14);
        btnCerrar.setMnemonic(KeyEvent.VK_E);
        btnCerrar.setDisplayedMnemonicIndex(0);
        btnCerrar.addActionListener(e -> dialogoAlerta.dispose());
        panelBoton.add(btnCerrar);

        dialogoAlerta.add(panelBoton, BorderLayout.SOUTH);
        SeguridadUtil.habilitarNavegacionFlechas(panelBoton);
        habilitarFlechasEntreBotones(btnUbicar, btnCerrar);

        TemaEcosistemaUtil.vincularVentana(dialogoAlerta, () -> {
            TemaEcosistemaUtil.aplicarTemaVentana(dialogoAlerta);
            lblInfo.setForeground(TemaEcosistemaUtil.isModoOscuro() ? new Color(248, 113, 113) : new Color(153, 27, 27));
            tablaBajos.setSelectionBackground(TemaEcosistemaUtil.acentoPrimario());
            tablaBajos.setSelectionForeground(Color.WHITE);
            btnUbicar.repaint();
            btnCerrar.repaint();
        });
        SeguridadUtil.aplicarBarraTitulo3D(dialogoAlerta, dialogoAlerta.getTitle(), dialogoAlerta::dispose, false);

        dialogoAlerta.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                dialogoAlerta.toFront();
                dialogoAlerta.requestFocus();
                SwingUtilities.invokeLater(() -> {
                    if (tablaBajos.getRowCount() > 0) {
                        tablaBajos.requestFocusInWindow();
                    } else {
                        btnCerrar.requestFocusInWindow();
                    }
                });
            }

            @Override
            public void windowClosed(WindowEvent e) {
                FrmLogin login = buscarFrmLogin();
                if (login != null && login.isVisible()) {
                    login.setVisible(false);
                }
                SwingUtilities.invokeLater(() -> {
                    FrmPrincipal.this.setVisible(true);
                    FrmPrincipal.this.toFront();
                    FrmPrincipal.this.requestFocus();
                    if (tablaProductos != null) {
                        tablaProductos.requestFocusInWindow();
                    }
                });
            }
        });

        dialogoAlerta.setVisible(true);
        tablaProductos.repaint();
        SwingUtilities.invokeLater(() -> {
            FrmPrincipal.this.toFront();
            tablaProductos.requestFocusInWindow();
        });
    }
}