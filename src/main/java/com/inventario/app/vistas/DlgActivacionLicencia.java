package com.inventario.app.vistas;

import com.inventario.app.utilidades.LicenciaUtil;
import static com.inventario.app.utilidades.LicenciaUtil.EstadoLicencia.ACTIVADA;
import static com.inventario.app.utilidades.LicenciaUtil.EstadoLicencia.PRUEBA_VIGENTE;
import com.inventario.app.utilidades.SeguridadUtil;
import com.inventario.app.utilidades.TemaEcosistemaUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class DlgActivacionLicencia extends JDialog {

    private boolean activadoExitosamente = false;
    private JTextField txtLlave;
    private JLabel lblTitulo;
    private JButton btnCopiar;
    private JButton btnActivar;
    private JButton btnSecundario;

    public DlgActivacionLicencia(Frame owner, LicenciaUtil.ResultadoVerificacion estadoActual, boolean bloqueoObligatorio) {
        super(owner, "Activación de Licencia — Sistema de Inventario", true);
        SeguridadUtil.aplicarIcono(this);
        configurarVentana(estadoActual, bloqueoObligatorio);
    }

    public boolean isActivadoExitosamente() {
        return activadoExitosamente;
    }

    private void configurarVentana(LicenciaUtil.ResultadoVerificacion info, boolean bloqueoObligatorio) {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        setSize(560, 390);
        setMinimumSize(new Dimension(520, 370));
        setLocationRelativeTo(getOwner());
        setDefaultCloseOperation(bloqueoObligatorio ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(12, 12));

        configurarAtajosTeclado(bloqueoObligatorio);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (txtLlave != null && txtLlave.isEnabled()) {
                    txtLlave.requestFocusInWindow();
                } else if (btnSecundario != null) {
                    btnSecundario.requestFocusInWindow();
                }
            }
        });

        JPanel panelNorte = new JPanel(new BorderLayout(6, 6));
        panelNorte.setBorder(BorderFactory.createEmptyBorder(15, 18, 5, 18));

        lblTitulo = new JLabel();
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 16));

        JLabel lblSubtitulo = new JLabel();
        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        switch (info.getEstado()) {
            case ACTIVADA:
                lblTitulo.setText("✔ Licencia Comercial Activada");
                lblSubtitulo.setText("Este equipo cuenta con una licencia permanente activa.");
                break;
            case PRUEBA_VIGENTE:
                lblTitulo.setText("Versión de Prueba (" + info.getDiasRestantes() + " días restantes)");
                lblSubtitulo.setText("Envíe su ID de Equipo al proveedor para adquirir su llave permanente.");
                break;
            case RELOJ_MANIPULADO:
                lblTitulo.setText("⚠ Error de Validación de Fecha del Sistema");
                lblSubtitulo.setText("Se detectó un cambio en el reloj de Windows. Corrija la fecha o active su licencia.");
                break;
            default:
                lblTitulo.setText("Período de Prueba de 30 Días Finalizado");
                lblSubtitulo.setText("Ingrese su llave de activación para continuar utilizando el sistema.");
                break;
        }

        panelNorte.add(lblTitulo, BorderLayout.NORTH);
        panelNorte.add(lblSubtitulo, BorderLayout.SOUTH);
        add(panelNorte, BorderLayout.NORTH);

        JPanel panelCentro = new JPanel(new GridBagLayout());
        panelCentro.setBorder(BorderFactory.createEmptyBorder(5, 18, 5, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panelCentro.add(new JLabel("1. Copie su ID de Equipo y envíelo para generar su clave:"), gbc);

        gbc.gridy = 1; gbc.gridwidth = 1; gbc.weightx = 1.0;
        JTextField txtHardwareId = new JTextField(info.getHardwareId());
        txtHardwareId.setEditable(false);
        txtHardwareId.setPreferredSize(new Dimension(0, 34));
        txtHardwareId.setFont(new Font("Consolas", Font.BOLD, 14));
        panelCentro.add(txtHardwareId, gbc);

        gbc.gridx = 1; gbc.weightx = 0.0;
        btnCopiar = crearBoton3D("Copiar ID", null, 12);
        btnCopiar.setPreferredSize(new Dimension(112, 34));
        btnCopiar.setMnemonic(KeyEvent.VK_I);
        btnCopiar.setDisplayedMnemonicIndex(7);
        btnCopiar.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(info.getHardwareId()), null);
            JOptionPane.showMessageDialog(this, "ID de Equipo copiado al portapapeles.", "Copiado", JOptionPane.INFORMATION_MESSAGE);
        });
        panelCentro.add(btnCopiar, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        panelCentro.add(new JLabel("2. Ingrese su Llave de Activación (Ej. ALEX-XXXX-XXXX-XXXX):"), gbc);

        gbc.gridy = 3;
        txtLlave = new JTextField();
        txtLlave.setPreferredSize(new Dimension(0, 34));
        txtLlave.setFont(new Font("Consolas", Font.BOLD, 14));
        txtLlave.setEnabled(info.getEstado() != LicenciaUtil.EstadoLicencia.ACTIVADA);
        txtLlave.addActionListener(e -> procesarActivacion());
        panelCentro.add(txtLlave, gbc);

        add(panelCentro, BorderLayout.CENTER);

        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));

        btnActivar = crearBoton3D("Activar Licencia", new Color(22, 163, 74), 14);
        btnActivar.setPreferredSize(new Dimension(150, 36));
        btnActivar.setMnemonic(KeyEvent.VK_A);
        btnActivar.setDisplayedMnemonicIndex(0);
        btnActivar.setEnabled(info.getEstado() != LicenciaUtil.EstadoLicencia.ACTIVADA);
        btnActivar.addActionListener(e -> procesarActivacion());
        panelSur.add(btnActivar);

        btnSecundario = crearBoton3D(bloqueoObligatorio ? "Salir del Sistema" : "Continuar Prueba", null, 14);
        btnSecundario.setPreferredSize(new Dimension(156, 36));
        btnSecundario.setMnemonic(bloqueoObligatorio ? KeyEvent.VK_S : KeyEvent.VK_C);
        btnSecundario.setDisplayedMnemonicIndex(0);
        btnSecundario.addActionListener(e -> ejecutarAccionSalida(bloqueoObligatorio));
        panelSur.add(btnSecundario);

        if (btnActivar.isEnabled()) {
            getRootPane().setDefaultButton(btnActivar);
        } else {
            getRootPane().setDefaultButton(btnSecundario);
        }

        SeguridadUtil.habilitarNavegacionFlechas(panelSur);
        add(panelSur, BorderLayout.SOUTH);

        TemaEcosistemaUtil.vincularVentana(this, () -> aplicarTemaDialogo(info.getEstado()));
        SeguridadUtil.aplicarBarraTitulo3D(this, getTitle(), () -> ejecutarAccionSalida(bloqueoObligatorio));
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

    private void aplicarTemaDialogo(LicenciaUtil.EstadoLicencia estado) {
        TemaEcosistemaUtil.aplicarTemaVentana(this);

        boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
        switch (estado) {
            case ACTIVADA:
                lblTitulo.setForeground(oscuro ? new Color(74, 222, 128) : new Color(22, 101, 52));
                break;
            case PRUEBA_VIGENTE:
                lblTitulo.setForeground(oscuro ? new Color(96, 165, 250) : new Color(30, 64, 175));
                break;
            default:
                lblTitulo.setForeground(oscuro ? new Color(248, 113, 113) : new Color(185, 28, 28));
                break;
        }

        btnCopiar.repaint();
        btnActivar.repaint();
        btnSecundario.repaint();
    }

    private void configurarAtajosTeclado(boolean bloqueoObligatorio) {
        JRootPane root = getRootPane();
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, InputEvent.ALT_DOWN_MASK), "menuSistemaAltEspacio");
        am.put("menuSistemaAltEspacio", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                mostrarMenuVentanaAltEspacio(bloqueoObligatorio);
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "salirConEsc");
        am.put("salirConEsc", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ejecutarAccionSalida(bloqueoObligatorio);
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaLicencia");
        am.put("alternarTemaLicencia", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                TemaEcosistemaUtil.alternarTema();
            }
        });
    }

    private void mostrarMenuVentanaAltEspacio(boolean bloqueoObligatorio) {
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

        JMenuItem itemCerrar = new JMenuItem(bloqueoObligatorio && !activadoExitosamente ? "Salir del Sistema" : "Cerrar");
        itemCerrar.setMnemonic(KeyEvent.VK_C);
        itemCerrar.addActionListener(e -> ejecutarAccionSalida(bloqueoObligatorio));
        menu.add(itemCerrar);

        menu.show(getRootPane(), 12, 12);
        SwingUtilities.invokeLater(menu::requestFocusInWindow);
    }

    private void ejecutarAccionSalida(boolean bloqueoObligatorio) {
        if (bloqueoObligatorio && !activadoExitosamente) {
            System.exit(0);
        } else {
            dispose();
        }
    }

    private void procesarActivacion() {
        String llave = txtLlave.getText().trim();
        if (LicenciaUtil.activarLicencia(llave)) {
            this.activadoExitosamente = true;
            JOptionPane.showMessageDialog(
                    this,
                    "¡Activación exitosa!\nEl sistema ahora opera en Edición Comercial Permanente.",
                    "Licencia Activada",
                    JOptionPane.INFORMATION_MESSAGE
            );
            dispose();
        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "La llave ingresada no es válida para este ID de Equipo.",
                    "Clave Inválida",
                    JOptionPane.ERROR_MESSAGE
            );
            txtLlave.selectAll();
            txtLlave.requestFocusInWindow();
        }
    }
}