package com.inventario.app.vistas;

import com.inventario.app.dao.MovimientoDAO;
import com.inventario.app.modelos.Movimiento;
import com.inventario.app.utilidades.SeguridadUtil;
import com.inventario.app.utilidades.TemaEcosistemaUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DlgHistorialMovimientos extends JDialog {

    private final MovimientoDAO movimientoDAO;
    private List<Movimiento> movimientosOriginales;
    private JTextField txtFiltro;
    private JTable tablaMovimientos;
    private DefaultTableModel modeloTabla;
    private JButton btnCerrar;
    private Timer timerDebounce;

    public DlgHistorialMovimientos(Frame owner) {
        super(owner, "Historial de Movimientos (Kardex) — v3.0.0", true);
        this.movimientoDAO = new MovimientoDAO();
        this.movimientosOriginales = new ArrayList<>();
        configurarVentana();
        cargarMovimientos();
    }

    private void configurarVentana() {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        setSize(900, 480);
        setMinimumSize(new Dimension(760, 420));
        SeguridadUtil.aplicarIcono(this);
        setLocationRelativeTo(getOwner());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        SeguridadUtil.vincularCierreConEsc(this, getRootPane());
        configurarAtajosTeclado();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (txtFiltro != null) {
                    txtFiltro.requestFocusInWindow();
                }
            }
        });

        JPanel panelSuperior = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        panelSuperior.setBorder(BorderFactory.createTitledBorder("Filtro de Movimientos"));

        JLabel lblFiltro = new JLabel("Buscar (Código, Producto, Tipo, Motivo o Usuario):");
        lblFiltro.setDisplayedMnemonic(KeyEvent.VK_B);
        lblFiltro.setDisplayedMnemonicIndex(0);
        panelSuperior.add(lblFiltro);

        txtFiltro = new JTextField(34);
        txtFiltro.setToolTipText("Filtra automáticamente mientras escribes (Ctrl+F)");
        lblFiltro.setLabelFor(txtFiltro);
        panelSuperior.add(txtFiltro);

        add(panelSuperior, BorderLayout.NORTH);

        String[] columnas = {"Fecha", "Código", "Producto", "Tipo", "Cantidad", "Stock Ant.", "Stock Act.", "Usuario", "Motivo / Detalle"};
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaMovimientos = new JTable(modeloTabla);
        tablaMovimientos.setRowHeight(24);
        tablaMovimientos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        configurarRenderizadorTipo();
        add(new JScrollPane(tablaMovimientos), BorderLayout.CENTER);

        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        btnCerrar = new JButton("Cerrar");
        btnCerrar.setMnemonic(KeyEvent.VK_C);
        btnCerrar.setDisplayedMnemonicIndex(0);
        btnCerrar.setFocusPainted(false);
        btnCerrar.addActionListener(e -> dispose());
        panelSur.add(btnCerrar);

        SeguridadUtil.habilitarNavegacionFlechas(panelSur);
        add(panelSur, BorderLayout.SOUTH);

        timerDebounce = new Timer(220, e -> aplicarFiltro());
        timerDebounce.setRepeats(false);

        txtFiltro.getDocument().addDocumentListener(new DocumentListener() {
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

        TemaEcosistemaUtil.vincularVentana(this, this::aplicarTemaDialogo);
        SeguridadUtil.aplicarBarraTitulo3D(this, getTitle(), this::dispose);
    }

    private void configurarAtajosTeclado() {
        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "enfocarFiltroKardex");
        am.put("enfocarFiltroKardex", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                txtFiltro.requestFocusInWindow();
                txtFiltro.selectAll();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, InputEvent.ALT_DOWN_MASK), "menuSistemaAltEspacio");
        am.put("menuSistemaAltEspacio", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                mostrarMenuVentanaAltEspacio();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaHistorial");
        am.put("alternarTemaHistorial", new AbstractAction() {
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

    private void configurarRenderizadorTipo() {
        tablaMovimientos.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                setFont(getFont().deriveFont(Font.BOLD));

                if (!isSelected) {
                    c.setBackground(TemaEcosistemaUtil.fondoTarjeta());
                    String tipo = value != null ? value.toString().toUpperCase() : "";
                    boolean oscuro = TemaEcosistemaUtil.isModoOscuro();

                    if (tipo.contains("ENTRADA") || tipo.contains("CREACION") || tipo.contains("SALDO")) {
                        c.setForeground(oscuro ? new Color(74, 222, 128) : new Color(22, 101, 52));
                    } else if (tipo.contains("SALIDA") || tipo.contains("ELIMINACION")) {
                        c.setForeground(oscuro ? new Color(248, 113, 113) : new Color(185, 28, 28));
                    } else {
                        c.setForeground(oscuro ? new Color(96, 165, 250) : new Color(30, 64, 175));
                    }
                }
                return c;
            }
        });
    }

    private void aplicarTemaDialogo() {
        TemaEcosistemaUtil.aplicarTemaVentana(this);

        tablaMovimientos.setSelectionBackground(TemaEcosistemaUtil.acentoPrimario());
        tablaMovimientos.setSelectionForeground(Color.WHITE);

        btnCerrar.setBackground(TemaEcosistemaUtil.acentoSecundario());
        btnCerrar.setForeground(Color.WHITE);
    }

    private void cargarMovimientos() {
        try {
            List<Movimiento> lista = movimientoDAO.listarTodos();
            movimientosOriginales = lista != null ? lista : new ArrayList<>();
        } catch (Exception ex) {
            movimientosOriginales = new ArrayList<>();
            JOptionPane.showMessageDialog(
                    this,
                    "No se pudo cargar el historial de movimientos:\n" + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
        aplicarFiltro();
    }

    private void aplicarFiltro() {
        String consulta = txtFiltro.getText() == null ? "" : txtFiltro.getText().trim().toLowerCase();
        modeloTabla.setRowCount(0);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");

        for (Movimiento m : movimientosOriginales) {
            Object rawFecha = invocarGetter(m, "getFechaHora", "getFecha");
            String fechaTexto = "";
            if (rawFecha instanceof Date) {
                fechaTexto = sdf.format((Date) rawFecha);
            } else if (rawFecha != null) {
                fechaTexto = String.valueOf(rawFecha);
            }

            String codigo = valorTexto(invocarGetter(m, "getCodigoProducto", "getCodigo"));
            String producto = valorTexto(invocarGetter(m, "getNombreProducto", "getNombre"));
            String tipo = valorTexto(invocarGetter(m, "getTipo", "getTipoMovimiento"));
            String cantidad = valorTexto(invocarGetter(m, "getCantidad"));
            String stockAnt = valorTexto(invocarGetter(m, "getStockAnterior"));
            String stockAct = valorTexto(invocarGetter(m, "getStockNuevo", "getStockActual", "getNuevoStock"));
            String usuario = valorTexto(invocarGetter(m, "getUsuario"));
            String motivo = valorTexto(invocarGetter(m, "getMotivo", "getDetalle"));

            String combinado = (fechaTexto + " " + codigo + " " + producto + " " + tipo + " "
                    + cantidad + " " + stockAnt + " " + stockAct + " " + usuario + " " + motivo).toLowerCase();

            if (consulta.isEmpty() || combinado.contains(consulta)) {
                modeloTabla.addRow(new Object[]{
                        fechaTexto, codigo, producto, tipo, cantidad, stockAnt, stockAct, usuario, motivo
                });
            }
        }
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