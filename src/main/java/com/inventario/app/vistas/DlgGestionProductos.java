package com.inventario.app.vistas;

import com.inventario.app.excepciones.CodigoDuplicadoException;
import com.inventario.app.excepciones.DatoInvalidoException;
import com.inventario.app.excepciones.ProductoNoEncontradoException;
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

public class DlgGestionProductos extends JDialog {

    private static final String[] CATEGORIAS_VALIDAS = {
            "Electrónica", "Oficina", "Abarrotes", "Limpieza", "Herramientas"
    };

    private final InventarioService servicio;
    private final boolean esPrivilegiado;
    private List<Producto> catalogoCompleto = new ArrayList<>();

    private JComboBox<String> cmbCriterioBusqueda;
    private JTextField txtBuscarProducto;
    private JComboBox<ProductoItem> cmbProductoExistente;

    private JTextField txtCodigo;
    private JTextField txtNombre;
    private JTextField txtDescripcion;
    private JComboBox<String> cmbCategoria;
    private JTextField txtPrecio;
    private JTextField txtStockInicial;
    private JTextField txtStockMinimo;

    private JButton btnFiltrar;
    private JButton btnNuevo;
    private JButton btnRegistrar;
    private JButton btnModificar;
    private JButton btnEliminar;
    private JButton btnCerrar;

    private String codigoAfectado;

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
                    + " (Stock: " + producto.getCantidadDisponible() + ")";
        }
    }

    public DlgGestionProductos(Frame owner, InventarioService servicio,
                               boolean esPrivilegiado, String codigoInicial) {
        super(owner, "Gestión de Productos — v3.0.0", true);
        this.servicio = (servicio != null) ? servicio : new InventarioService();
        this.esPrivilegiado = esPrivilegiado;
        configurarVentana();
        recargarCatalogo(codigoInicial);
    }

    public String getCodigoAfectado() {
        return codigoAfectado;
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
        setSize(740, 520);
        setMinimumSize(new Dimension(700, 490));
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
                    login.registrarVentanaAbierta(DlgGestionProductos.this, getTitle(), null);
                }
                if (txtCodigo != null && txtCodigo.isEditable()) {
                    txtCodigo.requestFocusInWindow();
                } else if (txtNombre != null) {
                    txtNombre.requestFocusInWindow();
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
                    login.notificarVentanaCerrada(DlgGestionProductos.this);
                }
            }
        });

        JPanel panelSeleccion = new JPanel(new GridBagLayout());
        panelSeleccion.setBorder(BorderFactory.createTitledBorder("Buscar y Seleccionar Producto Existente"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        panelSeleccion.add(new JLabel("Buscar por:"), gbc);

        cmbCriterioBusqueda = new JComboBox<>(new String[]{"Todos", "Código", "Nombre"});
        gbc.gridx = 1; gbc.weightx = 0.25;
        panelSeleccion.add(cmbCriterioBusqueda, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        panelSeleccion.add(new JLabel("Filtro:"), gbc);

        txtBuscarProducto = new JTextField();
        txtBuscarProducto.setToolTipText("Escribe código o nombre para filtrar el selector (Ctrl+F)");
        gbc.gridx = 3; gbc.weightx = 0.75;
        panelSeleccion.add(txtBuscarProducto, gbc);

        btnFiltrar = SeguridadUtil.crearBoton3D("Filtrar", false, 12);
        btnFiltrar.setPreferredSize(new Dimension(92, 32));
        btnFiltrar.setMnemonic(KeyEvent.VK_F);
        btnFiltrar.setDisplayedMnemonicIndex(0);
        btnFiltrar.addActionListener(e -> aplicarFiltroSelector(null));
        gbc.gridx = 4; gbc.weightx = 0;
        panelSeleccion.add(btnFiltrar, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        panelSeleccion.add(new JLabel("Producto:"), gbc);

        cmbProductoExistente = new JComboBox<>();
        cmbProductoExistente.addActionListener(e -> cargarProductoEnFormularioDesdeCombo());
        gbc.gridx = 1; gbc.gridy = 1; gbc.gridwidth = 4; gbc.weightx = 1.0;
        panelSeleccion.add(cmbProductoExistente, gbc);
        gbc.gridwidth = 1;

        add(panelSeleccion, BorderLayout.NORTH);

        JPanel panelCampos = new JPanel(new GridLayout(7, 2, 8, 8));
        panelCampos.setBorder(BorderFactory.createTitledBorder("Datos del Producto (Registro / Modificación)"));

        txtCodigo = new JTextField();
        txtNombre = new JTextField();
        txtDescripcion = new JTextField();
        cmbCategoria = new JComboBox<>(CATEGORIAS_VALIDAS);
        txtPrecio = new JTextField();
        txtStockInicial = new JTextField();
        txtStockMinimo = new JTextField(String.valueOf(Producto.STOCK_MINIMO_POR_DEFECTO));

        panelCampos.add(new JLabel("Código:"));
        panelCampos.add(txtCodigo);
        panelCampos.add(new JLabel("Nombre:"));
        panelCampos.add(txtNombre);
        panelCampos.add(new JLabel("Descripción:"));
        panelCampos.add(txtDescripcion);
        panelCampos.add(new JLabel("Categoría:"));
        panelCampos.add(cmbCategoria);
        panelCampos.add(new JLabel("Precio ($):"));
        panelCampos.add(txtPrecio);
        panelCampos.add(new JLabel("Cantidad / Existencias:"));
        panelCampos.add(txtStockInicial);
        panelCampos.add(new JLabel("Stock Mínimo (Alerta):"));
        panelCampos.add(txtStockMinimo);

        add(panelCampos, BorderLayout.CENTER);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));

        btnNuevo = SeguridadUtil.crearBoton3D("Limpiar / Nuevo", false, 14);
        btnNuevo.setPreferredSize(new Dimension(142, 36));
        btnNuevo.setMnemonic(KeyEvent.VK_N);
        btnNuevo.setDisplayedMnemonicIndex(10);
        btnNuevo.addActionListener(e -> prepararFormularioNuevo());
        panelBotones.add(btnNuevo);

        btnRegistrar = SeguridadUtil.crearBoton3D("Registrar", new Color(22, 163, 74), true, 14);
        btnRegistrar.setPreferredSize(new Dimension(112, 36));
        btnRegistrar.setMnemonic(KeyEvent.VK_R);
        btnRegistrar.setDisplayedMnemonicIndex(0);
        btnRegistrar.addActionListener(e -> accionRegistrar());
        panelBotones.add(btnRegistrar);

        btnModificar = SeguridadUtil.crearBoton3D("Modificar", TemaEcosistemaUtil.acentoPrimario(), true, 14);
        btnModificar.setPreferredSize(new Dimension(112, 36));
        btnModificar.setMnemonic(KeyEvent.VK_M);
        btnModificar.setDisplayedMnemonicIndex(0);
        btnModificar.addActionListener(e -> accionModificar());
        panelBotones.add(btnModificar);

        btnEliminar = SeguridadUtil.crearBoton3D("Eliminar", new Color(220, 38, 38), true, 14);
        btnEliminar.setPreferredSize(new Dimension(108, 36));
        btnEliminar.setMnemonic(KeyEvent.VK_E);
        btnEliminar.setDisplayedMnemonicIndex(0);
        btnEliminar.addActionListener(e -> accionEliminar());
        panelBotones.add(btnEliminar);

        btnCerrar = SeguridadUtil.crearBoton3D("Cerrar", false, 14);
        btnCerrar.setPreferredSize(new Dimension(102, 36));
        btnCerrar.setMnemonic(KeyEvent.VK_C);
        btnCerrar.setDisplayedMnemonicIndex(0);
        btnCerrar.addActionListener(e -> cerrarDialogo());
        panelBotones.add(btnCerrar);

        btnModificar.setEnabled(esPrivilegiado);
        btnEliminar.setEnabled(esPrivilegiado);

        txtBuscarProducto.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { aplicarFiltroSelector(null); }
            @Override public void removeUpdate(DocumentEvent e) { aplicarFiltroSelector(null); }
            @Override public void changedUpdate(DocumentEvent e) { aplicarFiltroSelector(null); }
        });

        SeguridadUtil.habilitarNavegacionFlechas(panelBotones);
        add(panelBotones, BorderLayout.SOUTH);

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

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaGestionProductos");
        am.put("alternarTemaGestionProductos", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                TemaEcosistemaUtil.alternarTema();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "enfocarFiltroProductos");
        am.put("enfocarFiltroProductos", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (txtBuscarProducto != null) {
                    txtBuscarProducto.requestFocusInWindow();
                    txtBuscarProducto.selectAll();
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
        for (JButton b : new JButton[]{btnFiltrar, btnNuevo, btnRegistrar, btnModificar, btnEliminar, btnCerrar}) {
            if (b != null) {
                b.repaint();
            }
        }
        actualizarEstiloCamposBloqueados();
    }

    private void actualizarEstiloCamposBloqueados() {
        Color fondoBloqueado = TemaEcosistemaUtil.fondoEncabezadoTabla();
        Color fondoEditable = TemaEcosistemaUtil.fondoInput();
        txtCodigo.setBackground(txtCodigo.isEditable() ? fondoEditable : fondoBloqueado);
        txtStockInicial.setBackground(txtStockInicial.isEditable() ? fondoEditable : fondoBloqueado);
    }

    private void recargarCatalogo(String codigoPreferido) {
        List<Producto> lista = servicio.listarProductos();
        catalogoCompleto = (lista != null) ? lista : new ArrayList<>();
        aplicarFiltroSelector(codigoPreferido);
    }

    private void aplicarFiltroSelector(String codigoPreferido) {
        String criterio = String.valueOf(cmbCriterioBusqueda.getSelectedItem());
        String filtro = txtBuscarProducto.getText() == null ? "" : txtBuscarProducto.getText().trim().toLowerCase();

        ProductoItem seleccionPrevia = (ProductoItem) cmbProductoExistente.getSelectedItem();
        String objetivoCodigo = (codigoPreferido != null)
                ? codigoPreferido
                : (seleccionPrevia != null ? seleccionPrevia.getProducto().getCodigo() : null);

        cmbProductoExistente.removeAllItems();
        int indiceSeleccion = -1;
        int idx = 0;

        for (Producto p : catalogoCompleto) {
            String cod = p.getCodigo() != null ? p.getCodigo().toLowerCase() : "";
            String nom = p.getNombre() != null ? p.getNombre().toLowerCase() : "";

            boolean coincide = filtro.isEmpty()
                    || ("Código".equalsIgnoreCase(criterio) && cod.contains(filtro))
                    || ("Nombre".equalsIgnoreCase(criterio) && nom.contains(filtro))
                    || ("Todos".equalsIgnoreCase(criterio) && (cod.contains(filtro) || nom.contains(filtro)));

            if (coincide) {
                cmbProductoExistente.addItem(new ProductoItem(p));
                if (objetivoCodigo != null && objetivoCodigo.equalsIgnoreCase(p.getCodigo())) {
                    indiceSeleccion = idx;
                }
                idx++;
            }
        }

        if (cmbProductoExistente.getItemCount() > 0) {
            cmbProductoExistente.setSelectedIndex(indiceSeleccion >= 0 ? indiceSeleccion : 0);
            cargarProductoEnFormularioDesdeCombo();
        } else {
            prepararFormularioNuevo();
        }
    }

    private void cargarProductoEnFormularioDesdeCombo() {
        ProductoItem item = (ProductoItem) cmbProductoExistente.getSelectedItem();
        if (item == null || item.getProducto() == null) {
            return;
        }
        Producto p = item.getProducto();
        txtCodigo.setText(p.getCodigo());
        txtCodigo.setEditable(false);
        txtNombre.setText(p.getNombre());
        txtDescripcion.setText(p.getDescripcion());
        cmbCategoria.setSelectedItem(p.getCategoria());
        txtPrecio.setText(String.valueOf(p.getPrecio()));
        txtStockInicial.setText(String.valueOf(p.getCantidadDisponible()));
        txtStockInicial.setEditable(false);
        txtStockMinimo.setText(String.valueOf(p.getStockMinimo()));
        actualizarEstiloCamposBloqueados();
    }

    private void prepararFormularioNuevo() {
        txtCodigo.setEditable(true);
        txtCodigo.setText("");
        txtNombre.setText("");
        txtDescripcion.setText("");
        cmbCategoria.setSelectedIndex(0);
        txtPrecio.setText("");
        txtStockInicial.setEditable(true);
        txtStockInicial.setText("0");
        txtStockMinimo.setText(String.valueOf(Producto.STOCK_MINIMO_POR_DEFECTO));
        actualizarEstiloCamposBloqueados();
        txtCodigo.requestFocusInWindow();
    }

    private void accionRegistrar() {
        try {
            Producto nuevo = new Producto(
                    txtCodigo.getText(),
                    txtNombre.getText(),
                    txtDescripcion.getText(),
                    String.valueOf(cmbCategoria.getSelectedItem()),
                    Double.parseDouble(txtPrecio.getText().trim()),
                    Integer.parseInt(txtStockInicial.getText().trim()),
                    Integer.parseInt(txtStockMinimo.getText().trim())
            );
            servicio.registrarProducto(nuevo);
            this.codigoAfectado = nuevo.getCodigo();
            JOptionPane.showMessageDialog(this, "Producto registrado correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
            recargarCatalogo(nuevo.getCodigo());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Verifique los valores numéricos (precio, existencias y stock mínimo).", "Error", JOptionPane.WARNING_MESSAGE);
        } catch (CodigoDuplicadoException | DatoInvalidoException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de Validación", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void accionModificar() {
        if (!esPrivilegiado) {
            JOptionPane.showMessageDialog(this, "Acceso denegado: Solo MASTER o ADMIN pueden modificar productos.", "Seguridad", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String codigo = txtCodigo.getText().trim();
        if (codigo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Seleccione o ingrese un producto para modificar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            Producto actual = servicio.buscarPorCodigo(codigo);
            double precio = Double.parseDouble(txtPrecio.getText().trim());
            if (precio <= 0) {
                throw new DatoInvalidoException("El precio debe ser mayor a 0.00.");
            }
            int stockMinimo = Integer.parseInt(txtStockMinimo.getText().trim());
            if (stockMinimo < 0) {
                throw new DatoInvalidoException("El stock mínimo no puede ser negativo.");
            }
            String nombre = txtNombre.getText().trim();
            if (nombre.isEmpty()) {
                throw new DatoInvalidoException("El nombre no puede quedar vacío.");
            }
            String descripcion = txtDescripcion.getText().trim();
            if (descripcion.isEmpty()) {
                throw new DatoInvalidoException("La descripción no puede quedar vacía.");
            }

            actual.setNombre(nombre);
            actual.setDescripcion(descripcion);
            actual.setCategoria(String.valueOf(cmbCategoria.getSelectedItem()));
            actual.setPrecio(precio);
            actual.setStockMinimo(stockMinimo);

            servicio.modificarProducto(actual);
            this.codigoAfectado = actual.getCodigo();
            JOptionPane.showMessageDialog(this, "Producto actualizado correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
            recargarCatalogo(actual.getCodigo());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "El precio y el stock mínimo deben ser números válidos.", "Error", JOptionPane.WARNING_MESSAGE);
        } catch (ProductoNoEncontradoException | DatoInvalidoException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de Validación", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void accionEliminar() {
        if (!esPrivilegiado) {
            JOptionPane.showMessageDialog(this, "Acceso denegado: Solo MASTER o ADMIN pueden eliminar productos.", "Seguridad", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String codigo = txtCodigo.getText().trim();
        if (codigo.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Seleccione un producto para eliminar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (JOptionPane.showConfirmDialog(
                this, "¿Desea eliminar definitivamente el producto " + codigo + "?",
                "Confirmar Eliminación", JOptionPane.YES_NO_OPTION
        ) == JOptionPane.YES_OPTION) {
            try {
                servicio.eliminarProducto(codigo);
                this.codigoAfectado = null;
                JOptionPane.showMessageDialog(this, "Producto eliminado correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                recargarCatalogo(null);
            } catch (ProductoNoEncontradoException | DatoInvalidoException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}