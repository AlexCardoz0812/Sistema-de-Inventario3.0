package com.inventario.app.vistas;

import com.inventario.app.dao.UsuarioDAO;
import com.inventario.app.modelos.Usuario;
import com.inventario.app.utilidades.SeguridadUtil;
import com.inventario.app.utilidades.TemaEcosistemaUtil;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.TitledBorder;

public class DlgGestionUsuarios extends JDialog {

    private JList<String> listaUsuarios;
    private DefaultListModel<String> modeloLista;
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JComboBox<String> cmbRoles;
    private JLabel lblRolActual;
    private JLabel lblNotaPass;
    private TitledBorder bordeLista;
    private TitledBorder bordeDetalle;
    private JButton btnCrear, btnModificar, btnLimpiar, btnEliminar, btnCerrar;
    private final UsuarioDAO usuarioDAO;
    private boolean enModoEdicion = false;
    private List<Usuario> listaUsuariosEnMemoria;

    public DlgGestionUsuarios(JFrame padre) {
        super(padre, "Panel Master - Gestión y Asignación de Roles", true);
        this.usuarioDAO = new UsuarioDAO();
        SeguridadUtil.aplicarIcono(this);
        configurarInterfaz();
        cargarListaUsuarios();
        SeguridadUtil.vincularCierreConEsc(this, this.getRootPane());
    }

    private void configurarInterfaz() {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        setSize(820, 430);
        setMinimumSize(new Dimension(760, 400));
        setLocationRelativeTo(getParent());
        setLayout(new BorderLayout(12, 12));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (txtUsername != null && txtUsername.isEditable()) {
                    txtUsername.requestFocusInWindow();
                }
            }
        });

        JPanel panelIzquierdo = new JPanel(new BorderLayout(5, 5));
        panelIzquierdo.setPreferredSize(new Dimension(220, 0));
        bordeLista = BorderFactory.createTitledBorder("Usuarios del Sistema (Alt+U / Ctrl+L)");
        panelIzquierdo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 0),
                bordeLista
        ));

        modeloLista = new DefaultListModel<>();
        listaUsuarios = new JList<>(modeloLista);
        listaUsuarios.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaUsuarios.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        listaUsuarios.setToolTipText("Lista de usuarios (Alt+U o Ctrl+L)");
        listaUsuarios.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) cargarUsuarioSeleccionado();
        });
        panelIzquierdo.add(new JScrollPane(listaUsuarios), BorderLayout.CENTER);
        add(panelIzquierdo, BorderLayout.WEST);

        JPanel panelCentral = new JPanel(new BorderLayout());
        bordeDetalle = BorderFactory.createTitledBorder("Detalle y Privilegios del Usuario");
        panelCentral.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(10, 0, 10, 10),
                bordeDetalle
        ));

        JPanel panelCampos = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 12, 8, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblUsuario = new JLabel("Nombre de Usuario:");
        lblUsuario.setDisplayedMnemonic(KeyEvent.VK_N);
        lblUsuario.setDisplayedMnemonicIndex(0);
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3; panelCampos.add(lblUsuario, gbc);

        txtUsername = new JTextField();
        txtUsername.setToolTipText("Nombre de usuario (Alt+N o Ctrl+U)");
        lblUsuario.setLabelFor(txtUsername);
        gbc.gridx = 1; gbc.weightx = 0.7; panelCampos.add(txtUsername, gbc);

        JLabel lblPass = new JLabel("Contraseña:");
        lblPass.setDisplayedMnemonic(KeyEvent.VK_P);
        lblPass.setDisplayedMnemonicIndex(0);
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.3; panelCampos.add(lblPass, gbc);

        txtPassword = new JPasswordField();
        txtPassword.setToolTipText("Contraseña (Alt+P o Ctrl+P)");
        lblPass.setLabelFor(txtPassword);
        gbc.gridx = 1; gbc.weightx = 0.7; panelCampos.add(txtPassword, gbc);

        gbc.gridx = 1; gbc.gridy = 2;
        lblNotaPass = new JLabel("*(Al modificar: deje vacío si desea conservar la actual)");
        lblNotaPass.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        panelCampos.add(lblNotaPass, gbc);

        JLabel lblRol = new JLabel("Rol / Privilegio:");
        lblRol.setDisplayedMnemonic(KeyEvent.VK_O);
        lblRol.setDisplayedMnemonicIndex(1);
        gbc.gridx = 0; gbc.gridy = 3; panelCampos.add(lblRol, gbc);

        cmbRoles = new JComboBox<>(new String[]{"OPERADOR", "ADMIN", "CONSULTA", "MASTER"});
        cmbRoles.setToolTipText("Rol del usuario (Alt+O)");
        lblRol.setLabelFor(cmbRoles);
        gbc.gridx = 1; panelCampos.add(cmbRoles, gbc);

        gbc.gridx = 0; gbc.gridy = 4; panelCampos.add(new JLabel("Estado:"), gbc);
        gbc.gridx = 1; lblRolActual = new JLabel("Modo: Creación de nuevo usuario");
        lblRolActual.setFont(new Font("Segoe UI", Font.BOLD, 12));
        panelCampos.add(lblRolActual, gbc);

        SeguridadUtil.configurarNavegacionVertical(txtUsername, txtPassword, cmbRoles);
        panelCentral.add(panelCampos, BorderLayout.CENTER);
        add(panelCentral, BorderLayout.CENTER);

        JPanel panelInferior = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));

        btnCrear = crearBoton3D("Crear Nuevo", new Color(22, 163, 74), 14);
        btnCrear.setPreferredSize(new Dimension(126, 36));
        btnCrear.setMnemonic(KeyEvent.VK_C);
        btnCrear.setDisplayedMnemonicIndex(0);
        btnCrear.addActionListener(e -> crearUsuario());
        panelInferior.add(btnCrear);

        btnModificar = crearBoton3D("Guardar Cambios", TemaEcosistemaUtil.acentoPrimario(), 14);
        btnModificar.setPreferredSize(new Dimension(148, 36));
        btnModificar.setMnemonic(KeyEvent.VK_G);
        btnModificar.setDisplayedMnemonicIndex(0);
        btnModificar.setEnabled(false);
        btnModificar.addActionListener(e -> modificarUsuario());
        panelInferior.add(btnModificar);

        btnEliminar = crearBoton3D("Eliminar Usuario", new Color(220, 38, 38), 14);
        btnEliminar.setPreferredSize(new Dimension(144, 36));
        btnEliminar.setMnemonic(KeyEvent.VK_E);
        btnEliminar.setDisplayedMnemonicIndex(0);
        btnEliminar.setEnabled(false);
        btnEliminar.addActionListener(e -> eliminarUsuarioSeleccionado());
        panelInferior.add(btnEliminar);

        btnLimpiar = crearBoton3D("Limpiar", null, 14);
        btnLimpiar.setPreferredSize(new Dimension(102, 36));
        btnLimpiar.setMnemonic(KeyEvent.VK_L);
        btnLimpiar.setDisplayedMnemonicIndex(0);
        btnLimpiar.addActionListener(e -> limpiarFormulario());
        panelInferior.add(btnLimpiar);

        btnCerrar = crearBoton3D("Cerrar", null, 14);
        btnCerrar.setPreferredSize(new Dimension(102, 36));
        btnCerrar.setMnemonic(KeyEvent.VK_R);
        btnCerrar.setDisplayedMnemonicIndex(5);
        btnCerrar.addActionListener(e -> dispose());
        panelInferior.add(btnCerrar);

        SeguridadUtil.habilitarNavegacionFlechas(panelInferior);
        add(panelInferior, BorderLayout.SOUTH);

        configurarAtajosRapidos();
        TemaEcosistemaUtil.vincularVentana(this, this::aplicarTemaDialogo);
        SeguridadUtil.aplicarBarraTitulo3D(this, getTitle(), this::dispose);
    }

    private void configurarAtajosRapidos() {
        InputMap im = this.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = this.getRootPane().getActionMap();

        Runnable enfocarListaUsuarios = () -> {
            listaUsuarios.requestFocusInWindow();
            if (modeloLista.getSize() > 0 && listaUsuarios.getSelectedIndex() < 0) {
                listaUsuarios.setSelectedIndex(0);
            }
        };

        Runnable enfocarNombreUsuario = () -> {
            if (!txtUsername.isEditable()) {
                limpiarFormulario();
            } else {
                txtUsername.requestFocusInWindow();
                txtUsername.selectAll();
            }
        };

        Runnable enfocarPassword = () -> {
            txtPassword.requestFocusInWindow();
            txtPassword.selectAll();
        };

        Runnable enfocarRol = () -> cmbRoles.requestFocusInWindow();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_U, InputEvent.ALT_DOWN_MASK), "irListaUsuariosAlt");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK), "irListaUsuariosCtrl");
        am.put("irListaUsuariosAlt", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { enfocarListaUsuarios.run(); }
        });
        am.put("irListaUsuariosCtrl", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { enfocarListaUsuarios.run(); }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.ALT_DOWN_MASK), "irNombreUsuarioAlt");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_U, InputEvent.CTRL_DOWN_MASK), "irNombreUsuarioCtrl");
        am.put("irNombreUsuarioAlt", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { enfocarNombreUsuario.run(); }
        });
        am.put("irNombreUsuarioCtrl", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { enfocarNombreUsuario.run(); }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.ALT_DOWN_MASK), "irPasswordAlt");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK), "irPasswordCtrl");
        am.put("irPasswordAlt", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { enfocarPassword.run(); }
        });
        am.put("irPasswordCtrl", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { enfocarPassword.run(); }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.ALT_DOWN_MASK), "irRolAlt");
        am.put("irRolAlt", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { enfocarRol.run(); }
        });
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
        btn.setMargin(new Insets(6, 10, 7, 10));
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

        Color texto = TemaEcosistemaUtil.textoPrincipal();
        bordeLista.setTitleColor(texto);
        bordeDetalle.setTitleColor(texto);

        listaUsuarios.setBackground(TemaEcosistemaUtil.fondoTarjeta());
        listaUsuarios.setForeground(texto);
        listaUsuarios.setSelectionBackground(TemaEcosistemaUtil.acentoPrimario());
        listaUsuarios.setSelectionForeground(Color.WHITE);

        lblNotaPass.setForeground(TemaEcosistemaUtil.textoSecundario());
        actualizarColoresEstado();

        btnCrear.repaint();
        btnModificar.repaint();
        btnEliminar.repaint();
        btnLimpiar.repaint();
        btnCerrar.repaint();
    }

    private void actualizarColoresEstado() {
        boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
        if (enModoEdicion) {
            lblRolActual.setForeground(oscuro ? new Color(251, 191, 36) : new Color(180, 80, 0));
            txtUsername.setBackground(TemaEcosistemaUtil.fondoEncabezadoTabla());
        } else {
            lblRolActual.setForeground(oscuro ? new Color(74, 222, 128) : new Color(40, 120, 40));
            txtUsername.setBackground(TemaEcosistemaUtil.fondoInput());
        }
    }

    private void cargarListaUsuarios() {
        modeloLista.clear();
        listaUsuariosEnMemoria = usuarioDAO.listarUsuarios();

        for (Usuario u : listaUsuariosEnMemoria) {
            modeloLista.addElement(u.getUsername());
        }
    }

    private void cargarUsuarioSeleccionado() {
        String seleccionado = listaUsuarios.getSelectedValue();
        if (seleccionado == null) return;

        for (Usuario u : listaUsuariosEnMemoria) {
            if (u.getUsername().equals(seleccionado)) {
                txtUsername.setText(u.getUsername());
                txtUsername.setEditable(false);
                txtPassword.setText("");
                cmbRoles.setSelectedItem(u.getRol());

                enModoEdicion = true;
                lblRolActual.setText("Modificando: " + u.getUsername() + " (Rol actual: " + u.getRol() + ")");
                actualizarColoresEstado();

                btnCrear.setEnabled(false);
                btnModificar.setEnabled(true);
                btnEliminar.setEnabled(!SeguridadUtil.MASTER_DEFAULT_USER.equalsIgnoreCase(u.getUsername()));
                break;
            }
        }
    }

    private void limpiarFormulario() {
        listaUsuarios.clearSelection();
        txtUsername.setText("");
        txtUsername.setEditable(true);
        txtPassword.setText("");
        cmbRoles.setSelectedIndex(0);
        enModoEdicion = false;
        lblRolActual.setText("Modo: Creación de nuevo usuario");
        actualizarColoresEstado();
        btnCrear.setEnabled(true);
        btnModificar.setEnabled(false);
        btnEliminar.setEnabled(false);
        txtUsername.requestFocusInWindow();
    }

    private void crearUsuario() {
        String username = txtUsername.getText().trim();
        char[] passChars = txtPassword.getPassword();
        String rol = (String) cmbRoles.getSelectedItem();

        if (username.isEmpty() || passChars.length == 0) {
            JOptionPane.showMessageDialog(this, "Para registrar un usuario debe ingresar el nombre y la contraseña inicial.", "Campos Incompletos", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String passPlana = new String(passChars);
        Arrays.fill(passChars, '0');
        String passHash = SeguridadUtil.hashearPassword(passPlana);

        Usuario nuevo = new Usuario(username, passHash, rol);
        if (usuarioDAO.crearUsuario(nuevo)) {
            JOptionPane.showMessageDialog(this, "¡Usuario '" + username + "' creado exitosamente con rol " + rol + "!", "Operación Exitosa", JOptionPane.INFORMATION_MESSAGE);
            cargarListaUsuarios();
            limpiarFormulario();
        } else {
            JOptionPane.showMessageDialog(this, "El nombre de usuario '" + username + "' ya existe en MongoDB.", "Usuario Duplicado", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void modificarUsuario() {
        String username = txtUsername.getText().trim();
        char[] passChars = txtPassword.getPassword();
        String nuevoRol = (String) cmbRoles.getSelectedItem();

        if (username.isEmpty()) return;

        String nuevoHash = null;
        if (passChars.length > 0) {
            String passPlana = new String(passChars);
            Arrays.fill(passChars, '0');
            nuevoHash = SeguridadUtil.hashearPassword(passPlana);
        }

        int confirmacion = JOptionPane.showConfirmDialog(this,
                "¿Confirmar actualización para el usuario '" + username + "'?\nNuevo rol: " + nuevoRol + (nuevoHash != null ? "\n(Se actualizará la contraseña)" : "\n(Contraseña sin cambios)"),
                "Confirmar Modificación", JOptionPane.YES_NO_OPTION);

        if (confirmacion == JOptionPane.YES_OPTION) {
            if (usuarioDAO.actualizarUsuario(username, nuevoHash, nuevoRol)) {
                JOptionPane.showMessageDialog(this, "Usuario '" + username + "' actualizado correctamente en MongoDB.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                cargarListaUsuarios();
                limpiarFormulario();
            } else {
                JOptionPane.showMessageDialog(this, "Error al actualizar los datos en la base de datos.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void eliminarUsuarioSeleccionado() {
        String username = txtUsername.getText().trim();
        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario de la lista para eliminar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (SeguridadUtil.MASTER_DEFAULT_USER.equalsIgnoreCase(username)) {
            JOptionPane.showMessageDialog(this, "El usuario administrador principal ('" + username + "') no puede ser eliminado.", "Acción no permitida", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int confirmacion = JOptionPane.showConfirmDialog(this, "¿Está seguro de eliminar permanentemente al usuario '" + username + "'?", "Confirmar Eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacion == JOptionPane.YES_OPTION) {
            if (usuarioDAO.eliminarUsuario(username)) {
                JOptionPane.showMessageDialog(this, "Usuario '" + username + "' eliminado correctamente.", "Operación Exitosa", JOptionPane.INFORMATION_MESSAGE);
                cargarListaUsuarios();
                limpiarFormulario();
            } else {
                JOptionPane.showMessageDialog(this, "No se pudo eliminar el usuario. Verifique la conexión con MongoDB.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}