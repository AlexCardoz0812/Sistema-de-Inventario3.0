package com.inventario.app.vistas;

import com.inventario.app.excepciones.DatoInvalidoException;
import com.inventario.app.excepciones.ProductoNoEncontradoException;
import com.inventario.app.excepciones.StockInsuficienteException;
import com.inventario.app.modelos.Producto;
import com.inventario.app.servicio.InventarioService;
import com.inventario.app.utilidades.SeguridadUtil;
import com.inventario.app.utilidades.TemaEcosistemaUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

public class DlgMovimientosStock extends JDialog {

    private static final String TIPO_ENTRADA = "ENTRADA (+)";
    private static final String TIPO_SALIDA = "SALIDA (-)";

    private final InventarioService servicio;
    private List<Producto> catalogoCompleto = new ArrayList<>();

    private JComboBox<String> cmbCriterioBusqueda;
    private JTextField txtBuscar;
    private JComboBox<ProductoItem> cmbProducto;
    private JComboBox<String> cmbTipoMovimiento;
    private JLabel lblStockActual;
    private JTextField txtCantidad;
    private JTextField txtMotivo;
    private JButton btnGuardar;
    private JButton btnCerrar;

    private String codigoMovido;
    private boolean alertaStockBajoGenerada;

    private static class ProductoItem {
        private final Producto producto;

        ProductoItem(Producto producto) {
            this.producto = producto;
        }

        Producto getProducto() {
            return producto;
        }

        @Override
        public String toString() {
            return producto.getCodigo() + " — " + producto.getNombre()
                    + " (Stock: " + producto.getCantidadDisponible() + " / Mín: " + producto.getStockMinimo() + ")";
        }
    }

    public DlgMovimientosStock(Frame owner, InventarioService servicio, String codigoInicial) {
        super(owner, "Movimientos de Stock — v3.0.0", true);
        this.servicio = (servicio != null) ? servicio : new InventarioService();
        configurarVentana();
        cargarProductos(codigoInicial);
    }

    public String getCodigoMovido() {
        return codigoMovido;
    }

    public boolean isAlertaStockBajoGenerada() {
        return alertaStockBajoGenerada;
    }

    private FrmLogin buscarFrmLogin() {
        for (Window w : Window.getWindows()) {
            if (w instanceof FrmLogin login && login.isDisplayable()) {
                return login;
            }
        }
        return null;
    }

    private void minimizarEnLogin() {
        FrmLogin login = buscarFrmLogin();
        if (login != null) {
            login.minimizarVentanaEnLogin(this, getTitle(), null);
        }
    }

    private void cerrarDialogo() {
        dispose();
        FrmLogin login = buscarFrmLogin();
        if (login != null) {
            login.notificarVentanaCerrada(this);
        }
    }

    private void configurarVentana() {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        SeguridadUtil.aplicarIcono(this);
        setSize(680, 430);
        setMinimumSize(new Dimension(640, 400));
        setLocationRelativeTo(getOwner());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        SeguridadUtil.vincularCierreConEsc(this, getRootPane());
        configurarAtajosTeclado();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                FrmLogin login = buscarFrmLogin();
                if (login != null) {
                    login.registrarVentanaAbierta(DlgMovimientosStock.this, getTitle(), null);
                }
                if (txtCantidad != null) {
                    txtCantidad.requestFocusInWindow();
                }
            }

            @Override
            public void windowIconified(WindowEvent e) {
                minimizarEnLogin();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                FrmLogin login = buscarFrmLogin();
                if (login != null) {
                    login.notificarVentanaCerrada(DlgMovimientosStock.this);
                }
            }
        });

        JPanel panelBusqueda = new JPanel(new GridBagLayout());
        panelBusqueda.setBorder(BorderFactory.createTitledBorder("Búsqueda y Selección de Producto"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        panelBusqueda.add(new JLabel("Buscar por:"), gbc);

        cmbCriterioBusqueda = new JComboBox<>(new String[]{"Todos", "Código", "Nombre", "Categoría"});
        gbc.gridx = 1; gbc.weightx = 0.25;
        panelBusqueda.add(cmbCriterioBusqueda, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        panelBusqueda.add(new JLabel("Filtro:"), gbc);

        txtBuscar = new JTextField();
        txtBuscar.setToolTipText("Busca por código, nombre o categoría (Ctrl+F)");
        gbc.gridx = 3; gbc.weightx = 0.75;
        panelBusqueda.add(txtBuscar, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        panelBusqueda.add(new JLabel("Producto:"), gbc);

        cmbProducto = new JComboBox<>();
        cmbProducto.addActionListener(e -> actualizarInfoStock());
        gbc.gridx = 1; gbc.gridy = 1; gbc.gridwidth = 3; gbc.weightx = 1.0;
        panelBusqueda.add(cmbProducto, gbc);
        gbc.gridwidth = 1;

        add(panelBusqueda, BorderLayout.NORTH);

        JPanel panelMovimiento = new JPanel(new GridLayout(4, 2, 8, 8));
        panelMovimiento.setBorder(BorderFactory.createTitledBorder("Detalle del Movimiento"));

        panelMovimiento.add(new JLabel("Tipo de Movimiento:"));
        cmbTipoMovimiento = new JComboBox<>(new String[]{TIPO_ENTRADA, TIPO_SALIDA});
        cmbTipoMovimiento.setToolTipText("Seleccione si es Entrada (+) o Salida (-)");
        panelMovimiento.add(cmbTipoMovimiento);

        panelMovimiento.add(new JLabel("Existencia Actual:"));
        lblStockActual = new JLabel("0");
        lblStockActual.setFont(new Font("Segoe UI", Font.BOLD, 13));
        panelMovimiento.add(lblStockActual);

        panelMovimiento.add(new JLabel("Cantidad:"));
        txtCantidad = new JTextField();
        panelMovimiento.add(txtCantidad);

        panelMovimiento.add(new JLabel("Motivo / Referencia:"));
        txtMotivo = new JTextField();
        panelMovimiento.add(txtMotivo);

        add(panelMovimiento, BorderLayout.CENTER);

        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));

        btnGuardar = SeguridadUtil.crearBoton3D("Registrar Movimiento", TemaEcosistemaUtil.acentoPrimario(), true, 14);
        btnGuardar.setPreferredSize(new Dimension(176, 36));
        btnGuardar.setMnemonic(KeyEvent.VK_G);
        btnGuardar.setDisplayedMnemonicIndex(2);
        btnGuardar.addActionListener(e -> ejecutarMovimiento());
        panelSur.add(btnGuardar);

        btnCerrar = SeguridadUtil.crearBoton3D("Cerrar", false, 14);
        btnCerrar.setPreferredSize(new Dimension(108, 36));
        btnCerrar.setMnemonic(KeyEvent.VK_C);
        btnCerrar.setDisplayedMnemonicIndex(0);
        btnCerrar.addActionListener(e -> cerrarDialogo());
        panelSur.add(btnCerrar);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrarCombo(null); }
            @Override public void removeUpdate(DocumentEvent e) { filtrarCombo(null); }
            @Override public void changedUpdate(DocumentEvent e) { filtrarCombo(null); }
        });
        cmbCriterioBusqueda.addActionListener(e -> filtrarCombo(null));

        SeguridadUtil.configurarNavegacionVertical(txtCantidad, txtMotivo, btnGuardar);
        getRootPane().setDefaultButton(btnGuardar);
        SeguridadUtil.habilitarNavegacionFlechas(panelSur);
        add(panelSur, BorderLayout.SOUTH);

        TemaEcosistemaUtil.vincularVentana(this, this::aplicarTemaDialogo);
        SeguridadUtil.aplicarBarraTitulo3D(this, getTitle(), this::cerrarDialogo);
    }

    private void configurarAtajosTeclado() {
        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, InputEvent.ALT_DOWN_MASK), "menuSistemaAltEspacio");
        am.put("menuSistemaAltEspacio", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                mostrarMenuVentanaAltEspacio();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaMovimientos");
        am.put("alternarTemaMovimientos", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                TemaEcosistemaUtil.alternarTema();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "enfocarFiltroMovimientos");
        am.put("enfocarFiltroMovimientos", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (txtBuscar != null) {
                    txtBuscar.requestFocusInWindow();
                    txtBuscar.selectAll();
                }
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

        JMenuItem itemMin = new JMenuItem("Minimizar");
        itemMin.setMnemonic(KeyEvent.VK_N);
        itemMin.addActionListener(e -> minimizarEnLogin());
        menu.add(itemMin);

        menu.addSeparator();

        JMenuItem itemCerrar = new JMenuItem("Cerrar");
        itemCerrar.setMnemonic(KeyEvent.VK_C);
        itemCerrar.addActionListener(e -> cerrarDialogo());
        menu.add(itemCerrar);

        menu.show(getRootPane(), 12, 12);
        SwingUtilities.invokeLater(menu::requestFocusInWindow);
    }

    private void aplicarTemaDialogo() {
        TemaEcosistemaUtil.aplicarTemaVentana(this);
        btnGuardar.repaint();
        btnCerrar.repaint();
        actualizarInfoStock();
    }

    private void cargarProductos(String codigoPreferido) {
        List<Producto> lista = servicio.listarProductos();
        catalogoCompleto = (lista != null) ? lista : new ArrayList<>();
        filtrarCombo(codigoPreferido);
    }

    private void filtrarCombo(String codigoPreferido) {
        String criterio = String.valueOf(cmbCriterioBusqueda.getSelectedItem());
        String filtro = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim().toLowerCase();

        ProductoItem actual = (ProductoItem) cmbProducto.getSelectedItem();
        String objetivo = (codigoPreferido != null)
                ? codigoPreferido
                : (actual != null ? actual.getProducto().getCodigo() : null);

        cmbProducto.removeAllItems();
        int idxSeleccion = -1;
        int i = 0;

        for (Producto p : catalogoCompleto) {
            String cod = p.getCodigo() != null ? p.getCodigo().toLowerCase() : "";
            String nom = p.getNombre() != null ? p.getNombre().toLowerCase() : "";
            String cat = p.getCategoria() != null ? p.getCategoria().toLowerCase() : "";

            boolean coincide = filtro.isEmpty()
                    || ("Código".equalsIgnoreCase(criterio) && cod.contains(filtro))
                    || ("Nombre".equalsIgnoreCase(criterio) && nom.contains(filtro))
                    || ("Categoría".equalsIgnoreCase(criterio) && cat.contains(filtro))
                    || ("Todos".equalsIgnoreCase(criterio) && (cod.contains(filtro) || nom.contains(filtro) || cat.contains(filtro)));

            if (coincide) {
                cmbProducto.addItem(new ProductoItem(p));
                if (objetivo != null && objetivo.equalsIgnoreCase(p.getCodigo())) {
                    idxSeleccion = i;
                }
                i++;
            }
        }

        if (cmbProducto.getItemCount() > 0) {
            cmbProducto.setSelectedIndex(idxSeleccion >= 0 ? idxSeleccion : 0);
        }
        actualizarInfoStock();
    }

    private void actualizarInfoStock() {
        ProductoItem item = (ProductoItem) cmbProducto.getSelectedItem();
        if (item == null || item.getProducto() == null) {
            lblStockActual.setText("Sin producto seleccionado");
            lblStockActual.setForeground(TemaEcosistemaUtil.textoSecundario());
            return;
        }
        Producto p = item.getProducto();
        boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
        lblStockActual.setText(p.getCantidadDisponible() + " unidades (Mínimo: " + p.getStockMinimo() + ")");
        lblStockActual.setForeground(
                p.isStockBajo()
                        ? (oscuro ? new Color(248, 113, 113) : new Color(153, 27, 27))
                        : (oscuro ? new Color(74, 222, 128) : new Color(21, 128, 61))
        );
    }

    private void ejecutarMovimiento() {
        ProductoItem item = (ProductoItem) cmbProducto.getSelectedItem();
        if (item == null || item.getProducto() == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un producto.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (txtCantidad.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese la cantidad del movimiento.", "Aviso", JOptionPane.WARNING_MESSAGE);
            txtCantidad.requestFocusInWindow();
            return;
        }

        String codigo = item.getProducto().getCodigo();
        boolean esEntrada = TIPO_ENTRADA.equals(String.valueOf(cmbTipoMovimiento.getSelectedItem()));

        try {
            int cantidad = Integer.parseInt(txtCantidad.getText().trim());
            String motivo = txtMotivo.getText().trim();

            if (esEntrada) {
                servicio.registrarEntrada(codigo, cantidad, motivo);
                this.codigoMovido = codigo;
                JOptionPane.showMessageDialog(this, "Entrada registrada correctamente en el Kárdex.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
            } else {
                servicio.registrarSalida(codigo, cantidad, motivo);
                this.codigoMovido = codigo;
                JOptionPane.showMessageDialog(this, "Salida registrada correctamente en el Kárdex.", "Éxito", JOptionPane.INFORMATION_MESSAGE);

                Producto actualizado = servicio.buscarPorCodigo(codigo);
                if (actualizado.isStockBajo()) {
                    this.alertaStockBajoGenerada = true;
                    String estado = actualizado.getCantidadDisponible() == 0
                            ? "AGOTADO (0 unidades)"
                            : "STOCK BAJO (" + actualizado.getCantidadDisponible() + " unidades / Mínimo: " + actualizado.getStockMinimo() + ")";
                    JOptionPane.showMessageDialog(
                            this,
                            "¡Alerta de Inventario Crítico!\n\n"
                                    + "El producto '" + actualizado.getNombre() + "' (" + actualizado.getCodigo() + ") "
                                    + "ha quedado en " + estado + ".",
                            "Aviso de Stock Bajo",
                            JOptionPane.WARNING_MESSAGE
                    );
                }
            }

            txtCantidad.setText("");
            txtMotivo.setText("");
            cargarProductos(codigo);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "La cantidad debe ser un número entero.", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (StockInsuficienteException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Stock Insuficiente", JOptionPane.WARNING_MESSAGE);
        } catch (ProductoNoEncontradoException | DatoInvalidoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}