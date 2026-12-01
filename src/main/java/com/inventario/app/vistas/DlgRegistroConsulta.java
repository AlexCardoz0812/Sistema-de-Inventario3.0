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
import java.awt.Frame;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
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
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;

public class DlgRegistroConsulta extends JDialog {

    private JPanel panelContenido;
    private JLabel lblInfo;
    private JTextField txtNuevoUsuario;
    private JPasswordField txtNuevaPassword;
    private JPasswordField txtConfirmarPassword;
    private JButton btnRegistrar;
    private JButton btnCancelar;
    private String usuarioCreado = null;

    public DlgRegistroConsulta(Frame parent, String usuarioInicial) {
        super(parent, "Registro de Usuario - Consulta", true);
        SeguridadUtil.aplicarIcono(this);
        configurarVentana();
        setLocationRelativeTo(parent);

        boolean tieneUsuarioInicial = usuarioInicial != null && !usuarioInicial.trim().isEmpty();
        if (tieneUsuarioInicial) {
            txtNuevoUsuario.setText(usuarioInicial.trim());
        }

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (tieneUsuarioInicial) {
                    txtNuevaPassword.requestFocusInWindow();
                } else {
                    txtNuevoUsuario.requestFocusInWindow();
                }
            }
        });

        getRootPane().setDefaultButton(btnRegistrar);
        SeguridadUtil.vincularCierreConEsc(this, getRootPane());
        configurarAtajosTeclado();
        SeguridadUtil.configurarNavegacionVertical(txtNuevoUsuario, txtNuevaPassword, txtConfirmarPassword, btnRegistrar);
    }

    private void configurarVentana() {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        setSize(420, 360);
        setMinimumSize(new Dimension(390, 340));

        panelContenido = new JPanel(new BorderLayout(10, 12));
        panelContenido.setBorder(BorderFactory.createEmptyBorder(15, 24, 15, 24));
        setContentPane(panelContenido);

        lblInfo = new JLabel("<html><i>Su cuenta se creará automáticamente con rol de <b>Consulta</b> (solo lectura).</i></html>");
        panelContenido.add(lblInfo, BorderLayout.NORTH);

        JPanel panelCampos = new JPanel(new GridLayout(3, 1, 8, 8));

        JPanel pUser = new JPanel(new BorderLayout(0, 4));
        JLabel lblUsuario = new JLabel("Nombre de usuario:");
        lblUsuario.setDisplayedMnemonic(KeyEvent.VK_U);
        txtNuevoUsuario = new JTextField();
        lblUsuario.setLabelFor(txtNuevoUsuario);
        pUser.add(lblUsuario, BorderLayout.NORTH);
        pUser.add(txtNuevoUsuario, BorderLayout.CENTER);
        panelCampos.add(pUser);

        JPanel pPass = new JPanel(new BorderLayout(0, 4));
        JLabel lblPass = new JLabel("Contraseña:");
        lblPass.setDisplayedMnemonic(KeyEvent.VK_N);
        txtNuevaPassword = new JPasswordField();
        lblPass.setLabelFor(txtNuevaPassword);
        pPass.add(lblPass, BorderLayout.NORTH);
        pPass.add(txtNuevaPassword, BorderLayout.CENTER);
        panelCampos.add(pPass);

        JPanel pConfirm = new JPanel(new BorderLayout(0, 4));
        JLabel lblConfirm = new JLabel("Confirmar contraseña:");
        lblConfirm.setDisplayedMnemonic(KeyEvent.VK_M);
        txtConfirmarPassword = new JPasswordField();
        lblConfirm.setLabelFor(txtConfirmarPassword);
        txtConfirmarPassword.addActionListener(e -> procesarRegistro());
        pConfirm.add(lblConfirm, BorderLayout.NORTH);
        pConfirm.add(txtConfirmarPassword, BorderLayout.CENTER);
        panelCampos.add(pConfirm);

        panelContenido.add(panelCampos, BorderLayout.CENTER);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));

        btnRegistrar = crearBoton3D("Crear Cuenta", TemaEcosistemaUtil.acentoPrimario(), 14);
        btnRegistrar.setPreferredSize(new Dimension(134, 36));
        btnRegistrar.setMnemonic(KeyEvent.VK_C);
        btnRegistrar.setDisplayedMnemonicIndex(0);
        btnRegistrar.addActionListener(e -> procesarRegistro());

        btnCancelar = crearBoton3D("Cancelar", null, 14);
        btnCancelar.setPreferredSize(new Dimension(112, 36));
        btnCancelar.setMnemonic(KeyEvent.VK_A);
        btnCancelar.setDisplayedMnemonicIndex(1);
        btnCancelar.addActionListener(e -> dispose());

        panelBotones.add(btnRegistrar);
        panelBotones.add(btnCancelar);

        SeguridadUtil.habilitarNavegacionFlechas(panelBotones);
        panelContenido.add(panelBotones, BorderLayout.SOUTH);

        TemaEcosistemaUtil.vincularVentana(this, this::aplicarTemaDialogo);
        SeguridadUtil.aplicarBarraTitulo3D(this, getTitle(), this::dispose);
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

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaRegistroConsulta");
        am.put("alternarTemaRegistroConsulta", new AbstractAction() {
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

        lblInfo.setForeground(TemaEcosistemaUtil.textoSecundario());

        btnRegistrar.repaint();
        btnCancelar.repaint();
    }

    private void procesarRegistro() {
        String user = txtNuevoUsuario.getText().trim();
        char[] pass1 = txtNuevaPassword.getPassword();
        char[] pass2 = txtConfirmarPassword.getPassword();

        if (user.isEmpty() || pass1.length == 0 || pass2.length == 0) {
            JOptionPane.showMessageDialog(this, "Complete todos los campos.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (user.equalsIgnoreCase(SeguridadUtil.MASTER_DEFAULT_USER)) {
            JOptionPane.showMessageDialog(this, "Ese nombre de usuario está reservado.", "Error", JOptionPane.ERROR_MESSAGE);
            txtNuevoUsuario.requestFocusInWindow();
            return;
        }

        if (!Arrays.equals(pass1, pass2)) {
            JOptionPane.showMessageDialog(this, "Las contraseñas no coinciden.", "Error", JOptionPane.ERROR_MESSAGE);
            txtConfirmarPassword.setText("");
            txtConfirmarPassword.requestFocusInWindow();
            return;
        }

        String passPlana = new String(pass1);
        Arrays.fill(pass1, '0');
        Arrays.fill(pass2, '0');

        UsuarioDAO dao = new UsuarioDAO();

        if (dao.existeUsuario(user)) {
            JOptionPane.showMessageDialog(this, "El usuario '" + user + "' ya está registrado. Elija otro.", "Usuario duplicado", JOptionPane.WARNING_MESSAGE);
            txtNuevoUsuario.requestFocusInWindow();
            return;
        }

        String passHash = SeguridadUtil.hashearPassword(passPlana);
        Usuario nuevoConsulta = new Usuario(user, passHash, "CONSULTA");

        if (dao.crearUsuario(nuevoConsulta)) {
            this.usuarioCreado = user;
            JOptionPane.showMessageDialog(this, "Cuenta con rol Consulta creada exitosamente.\nYa puede iniciar sesión.", "Registro Completado", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "No se pudo guardar el usuario. Verifique que el servicio de MongoDB esté activo.", "Error de Conexión", JOptionPane.ERROR_MESSAGE);
        }
    }

    public String getUsuarioCreado() {
        return usuarioCreado;
    }
}