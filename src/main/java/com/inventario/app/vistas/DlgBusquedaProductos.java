package com.inventario.app.vistas;

import com.inventario.app.modelos.Producto;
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
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

public class DlgBusquedaProductos extends JDialog {

    private static final String CRITERIO_TODOS = "Todos los campos";
    private static final String CRITERIO_CODIGO = "Código";
    private static final String CRITERIO_NOMBRE = "Nombre";
    private static final String CRITERIO_CATEGORIA = "Categoría";

    private final List<Producto> productosOriginales;
    private JComboBox<String> cmbCriterio;
    private JTextField txtFiltro;
    private JTable tablaResultados;
    private DefaultTableModel modeloTabla;
    private JButton btnSeleccionar;
    private JButton btnCancelar;
    private Timer timerDebounce;
    private String codigoSeleccionado;

    public DlgBusquedaProductos(Frame owner, List<Producto> productos) {
        super(owner, "Buscar Producto — v3.0.0", true);
        this.productosOriginales = productos != null ? productos : new ArrayList<>();
        configurarVentana();
        cargarProductos(this.productosOriginales);
    }

    public String getCodigoSeleccionado() {
        return codigoSeleccionado;
    }

    private void configurarVentana() {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        setSize(860, 500);
        setMinimumSize(new Dimension(760, 440));
        SeguridadUtil.aplicarIcono(this);
        setLocationRelativeTo(getOwner());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        SeguridadUtil.vincularCierreConEsc(this, getRootPane());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (txtFiltro != null) {
                    txtFiltro.requestFocusInWindow();
                }
            }
        });

        JPanel panelSuperior = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        panelSuperior.setBorder(BorderFactory.createTitledBorder("Búsqueda en Tiempo Real"));

        panelSuperior.add(new JLabel("Buscar por:"));
        cmbCriterio = new JComboBox<>(new String[]{
                CRITERIO_TODOS,
                CRITERIO_CODIGO,
                CRITERIO_NOMBRE,
                CRITERIO_CATEGORIA
        });
        cmbCriterio.setToolTipText("Elige en qué campo buscar");
        cmbCriterio.addActionListener(e -> aplicarFiltro());
        panelSuperior.add(cmbCriterio);

        JLabel lblBuscar = new JLabel("Filtro:");
        lblBuscar.setDisplayedMnemonic(KeyEvent.VK_B);
        lblBuscar.setDisplayedMnemonicIndex(0);
        panelSuperior.add(lblBuscar);

        txtFiltro = new JTextField(28);
        txtFiltro.setToolTipText("Escribe para filtrar al instante (Ctrl+F para enfocar)");
        lblBuscar.setLabelFor(txtFiltro);
        panelSuperior.add(txtFiltro);

        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "enfocarFiltro");
        am.put("enfocarFiltro", new AbstractAction() {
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

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaBusqueda");
        am.put("alternarTemaBusqueda", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                TemaEcosistemaUtil.alternarTema();
            }
        });

        add(panelSuperior, BorderLayout.NORTH);

        String[] columnas = {
                "Código", "Nombre", "Descripción", "Categoría", "Precio ($)", "Existencias", "Mín."
        };
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaResultados = new JTable(modeloTabla);
        tablaResultados.setRowHeight(25);
        tablaResultados.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaResultados.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tablaResultados.getSelectedRow() != -1) {
                    confirmarSeleccion();
                }
            }
        });
        tablaResultados.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && tablaResultados.getSelectedRow() != -1) {
                    e.consume();
                    confirmarSeleccion();
                }
            }
        });

        add(new JScrollPane(tablaResultados), BorderLayout.CENTER);

        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));

        btnSeleccionar = crearBoton3D("Seleccionar", TemaEcosistemaUtil.acentoPrimario(), 14);
        btnSeleccionar.setPreferredSize(new Dimension(132, 36));
        btnSeleccionar.setMnemonic(KeyEvent.VK_S);
        btnSeleccionar.setDisplayedMnemonicIndex(0);
        btnSeleccionar.addActionListener(e -> confirmarSeleccion());
        panelSur.add(btnSeleccionar);

        btnCancelar = crearBoton3D("Cancelar", null, 14);
        btnCancelar.setPreferredSize(new Dimension(116, 36));
        btnCancelar.setMnemonic(KeyEvent.VK_C);
        btnCancelar.setDisplayedMnemonicIndex(0);
        btnCancelar.addActionListener(e -> dispose());
        panelSur.add(btnCancelar);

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

        txtFiltro.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DOWN && modeloTabla.getRowCount() > 0) {
                    tablaResultados.requestFocusInWindow();
                    tablaResultados.setRowSelectionInterval(0, 0);
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER && modeloTabla.getRowCount() > 0) {
                    if (tablaResultados.getSelectedRow() == -1) {
                        tablaResultados.setRowSelectionInterval(0, 0);
                    }
                    confirmarSeleccion();
                }
            }
        });

        TemaEcosistemaUtil.vincularVentana(this, this::aplicarTemaDialogo);
        SeguridadUtil.aplicarBarraTitulo3D(this, getTitle(), this::dispose);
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
                Color baseHover = baseReposo.brighter();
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

                    g2.setColor(base.darker());
                    g2.fillRoundRect(1, offsetY + 2, w - 2, altoCuerpo, radio, radio);
                }

                Color topColor = presionado ? base.darker() : base.brighter();
                Color bottomColor = presionado ? base.brighter() : base.darker();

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

    private void aplicarTemaDialogo() {
        TemaEcosistemaUtil.aplicarTemaVentana(this);

        btnSeleccionar.repaint();
        btnCancelar.repaint();

        tablaResultados.setSelectionBackground(TemaEcosistemaUtil.acentoPrimario());
        tablaResultados.setSelectionForeground(Color.WHITE);
        tablaResultados.repaint();
    }

    private void aplicarFiltro() {
        String consulta = txtFiltro.getText() == null ? "" : txtFiltro.getText().trim().toLowerCase();
        if (consulta.isEmpty()) {
            cargarProductos(productosOriginales);
            return;
        }

        String criterio = cmbCriterio != null ? String.valueOf(cmbCriterio.getSelectedItem()) : CRITERIO_TODOS;
        List<Producto> filtrados = new ArrayList<>();

        for (Producto p : productosOriginales) {
            String cod = p.getCodigo() != null ? p.getCodigo().toLowerCase() : "";
            String nom = p.getNombre() != null ? p.getNombre().toLowerCase() : "";
            String cat = p.getCategoria() != null ? p.getCategoria().toLowerCase() : "";
            String desc = p.getDescripcion() != null ? p.getDescripcion().toLowerCase() : "";

            boolean coincide;
            switch (criterio) {
                case CRITERIO_CODIGO:
                    coincide = cod.contains(consulta);
                    break;
                case CRITERIO_NOMBRE:
                    coincide = nom.contains(consulta);
                    break;
                case CRITERIO_CATEGORIA:
                    coincide = cat.contains(consulta);
                    break;
                case CRITERIO_TODOS:
                default:
                    coincide = cod.contains(consulta) || nom.contains(consulta)
                            || cat.contains(consulta) || desc.contains(consulta);
                    break;
            }

            if (coincide) {
                filtrados.add(p);
            }
        }
        cargarProductos(filtrados);
    }

    private void cargarProductos(List<Producto> lista) {
        modeloTabla.setRowCount(0);
        for (Producto p : lista) {
            modeloTabla.addRow(new Object[]{
                    p.getCodigo(),
                    p.getNombre(),
                    p.getDescripcion(),
                    p.getCategoria(),
                    String.format("%.2f", p.getPrecio()),
                    p.getCantidadDisponible(),
                    p.getStockMinimo()
            });
        }
        if (modeloTabla.getRowCount() > 0) {
            tablaResultados.setRowSelectionInterval(0, 0);
        }
    }

    private void confirmarSeleccion() {
        int fila = tablaResultados.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un producto de la lista.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        this.codigoSeleccionado = String.valueOf(modeloTabla.getValueAt(fila, 0));
        dispose();
    }
}