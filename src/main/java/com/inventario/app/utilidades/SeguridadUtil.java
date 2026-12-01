package com.inventario.app.utilidades;

import com.inventario.app.vistas.FrmLogin;
import java.awt.AWTKeyStroke;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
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
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRootPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.MenuSelectionManager;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.text.JTextComponent;

public class SeguridadUtil {

    public static final String MASTER_DEFAULT_USER = "admin";
    private static Image imagenIconoCache;
    private static boolean intentoCargaRealizado = false;

    private static final String[] RUTAS_ICONO = {
        "/icono.png",
        "/com/inventario/app/vistas/icono.png",
        "/icono.ico",
        "/com/inventario/app/vistas/icono.ico"
    };

    public static String hashearPassword(String passwordPlana) {
        if (passwordPlana == null || passwordPlana.trim().isEmpty()) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedhash = digest.digest(passwordPlana.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * encodedhash.length);
            for (byte b : encodedhash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error al calcular hash SHA-256", e);
        }
    }

    public static Image obtenerIconoAplicacion() {
        if (imagenIconoCache != null) {
            return imagenIconoCache;
        }
        if (intentoCargaRealizado) {
            return null;
        }
        intentoCargaRealizado = true;

        for (String ruta : RUTAS_ICONO) {
            Image img = cargarImagenDesdeRuta(ruta);
            if (img != null) {
                imagenIconoCache = img;
                return imagenIconoCache;
            }
        }

        System.err.println("[SeguridadUtil] No se pudo cargar el ícono de la aplicación desde ninguna ruta conocida.");
        return null;
    }

    private static Image cargarImagenDesdeRuta(String ruta) {
        try (InputStream is = SeguridadUtil.class.getResourceAsStream(ruta)) {
            if (is != null) {
                Image img = ImageIO.read(is);
                if (img != null && img.getWidth(null) > 0) {
                    return img;
                }
            }
        } catch (Exception ignored) {
        }

        try {
            var url = SeguridadUtil.class.getResource(ruta);
            if (url != null) {
                Image img = new ImageIcon(url).getImage();
                if (img != null && img.getWidth(null) > 0) {
                    return img;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static void aplicarIcono(Window ventana) {
        if (ventana == null) {
            return;
        }
        Image icono = obtenerIconoAplicacion();
        if (icono != null) {
            ventana.setIconImage(icono);
        }
    }

    public static void vincularCierreConEsc(Window ventana, JRootPane rootPane) {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cerrarVentanaConEsc");
        rootPane.getActionMap().put("cerrarVentanaConEsc", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ventana.dispose();
            }
        });
    }

    public static void habilitarNavegacionFlechas(JComponent panel) {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);

        Set<AWTKeyStroke> teclasAdelante = new HashSet<>(
                panel.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS));
        teclasAdelante.add(AWTKeyStroke.getAWTKeyStroke(KeyEvent.VK_RIGHT, 0));
        teclasAdelante.add(AWTKeyStroke.getAWTKeyStroke(KeyEvent.VK_DOWN, 0));
        panel.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, teclasAdelante);

        Set<AWTKeyStroke> teclasAtras = new HashSet<>(
                panel.getFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS));
        teclasAtras.add(AWTKeyStroke.getAWTKeyStroke(KeyEvent.VK_LEFT, 0));
        teclasAtras.add(AWTKeyStroke.getAWTKeyStroke(KeyEvent.VK_UP, 0));
        panel.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, teclasAtras);

        for (Component comp : panel.getComponents()) {
            if (comp instanceof JButton btn) {
                configurarEnterYRepintadoPorFoco(btn);
            }
        }
    }

    public static void configurarNavegacionVertical(Component... componentes) {
        for (int i = 0; i < componentes.length; i++) {
            final int index = i;
            componentes[i].addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_DOWN && index < componentes.length - 1) {
                        componentes[index + 1].requestFocusInWindow();
                    } else if (e.getKeyCode() == KeyEvent.VK_UP && index > 0) {
                        componentes[index - 1].requestFocusInWindow();
                    }
                }
            });
        }
    }

    private static FrmLogin buscarFrmLoginActivo() {
        for (Window w : Window.getWindows()) {
            if (w instanceof FrmLogin fl && fl.isDisplayable()) {
                return fl;
            }
        }
        return null;
    }

    private static void minimizarVentanaConSoporteLogin(Window ventana, String tituloFallback, boolean permitirMinMax) {
        if (!permitirMinMax || ventana == null) {
            return;
        }
        FrmLogin loginActivo = buscarFrmLoginActivo();
        if (loginActivo != null && !(ventana instanceof FrmLogin)) {
            String titActual = obtenerTituloVentana(ventana, tituloFallback);
            loginActivo.minimizarVentanaEnLogin(ventana, titActual, null);
            return;
        }
        if (ventana instanceof Frame frame) {
            try {
                frame.setShape(null);
            } catch (UnsupportedOperationException ignored) {
            }
            frame.setExtendedState(frame.getExtendedState() | Frame.ICONIFIED);
        } else if (ventana instanceof JDialog dialog) {
            Window owner = dialog.getOwner();
            dialog.setVisible(false);
            if (owner instanceof Frame ownerFrame) {
                ownerFrame.setExtendedState(ownerFrame.getExtendedState() | Frame.ICONIFIED);
            }
        }
    }

    private static void cerrarVentanaConSoporteLogin(Window ventana, Runnable accionCerrar) {
        if (accionCerrar != null) {
            accionCerrar.run();
        } else if (ventana != null) {
            ventana.dispose();
        }
        FrmLogin loginActivo = buscarFrmLoginActivo();
        if (loginActivo != null && !(ventana instanceof FrmLogin)) {
            loginActivo.notificarVentanaCerrada(ventana);
        }
    }

    private static String obtenerTituloVentana(Window ventana, String fallback) {
        if (ventana instanceof JDialog d && d.getTitle() != null && !d.getTitle().isBlank()) {
            return d.getTitle();
        }
        if (ventana instanceof Frame f && f.getTitle() != null && !f.getTitle().isBlank()) {
            return f.getTitle();
        }
        return fallback;
    }

    private static void refrescarVentana(Window ventana) {
        ventana.revalidate();
        ventana.repaint();
    }

    public static void habilitarMenuSistemaTecladoYMouse(Window ventana, JComponent zonaBarraTitulo, Runnable accionCerrar) {
        habilitarMenuSistemaTecladoYMouse(ventana, zonaBarraTitulo, accionCerrar, true);
    }

    public static void habilitarMenuSistemaTecladoYMouse(Window ventana, JComponent zonaBarraTitulo,
                                                         Runnable accionCerrar, boolean permitirMinMax) {
        if (ventana == null) {
            return;
        }

        final Rectangle[] boundsRestaurar = {null};
        final boolean[] maximizadoDialogo = {false};
        String tituloFallback = (ventana instanceof JDialog d) ? d.getTitle() : "";

        Runnable ejecutarMinimizar = () -> minimizarVentanaConSoporteLogin(ventana, tituloFallback, permitirMinMax);

        Runnable ejecutarMaximizarRestaurar = () -> {
            if (!permitirMinMax) {
                return;
            }
            Rectangle areaUtil = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            if (ventana instanceof Frame frame) {
                if ((frame.getExtendedState() & Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH) {
                    frame.setExtendedState(Frame.NORMAL);
                } else {
                    frame.setMaximizedBounds(areaUtil);
                    frame.setExtendedState(Frame.MAXIMIZED_BOTH);
                }
            } else if (!maximizadoDialogo[0]) {
                boundsRestaurar[0] = ventana.getBounds();
                ventana.setBounds(areaUtil);
                maximizadoDialogo[0] = true;
            } else {
                if (boundsRestaurar[0] != null) {
                    ventana.setBounds(boundsRestaurar[0]);
                }
                maximizadoDialogo[0] = false;
            }
            refrescarVentana(ventana);
        };

        Runnable ejecutarCerrar = () -> cerrarVentanaConSoporteLogin(ventana, accionCerrar);

        JPopupMenu menu = new JPopupMenu();

        JMenuItem itemMin = new JMenuItem("Minimizar (N)");
        itemMin.setMnemonic(KeyEvent.VK_N);
        itemMin.setEnabled(permitirMinMax);
        itemMin.addActionListener(e -> ejecutarMinimizar.run());

        JMenuItem itemMax = new JMenuItem("Maximizar / Restaurar (X)");
        itemMax.setMnemonic(KeyEvent.VK_X);
        itemMax.setEnabled(permitirMinMax);
        itemMax.addActionListener(e -> ejecutarMaximizarRestaurar.run());

        JMenuItem itemCerrar = new JMenuItem("Cerrar (C)");
        itemCerrar.setMnemonic(KeyEvent.VK_C);
        itemCerrar.addActionListener(e -> ejecutarCerrar.run());

        if (permitirMinMax) {
            menu.add(itemMin);
            menu.add(itemMax);
            menu.addSeparator();
        }
        menu.add(itemCerrar);

        menu.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                char c = Character.toUpperCase(e.getKeyChar());
                if (permitirMinMax && (e.getKeyCode() == KeyEvent.VK_N || c == 'N')) {
                    cerrarMenuPopup(menu);
                    ejecutarMinimizar.run();
                } else if (permitirMinMax && (e.getKeyCode() == KeyEvent.VK_X || c == 'X')) {
                    cerrarMenuPopup(menu);
                    ejecutarMaximizarRestaurar.run();
                } else if (e.getKeyCode() == KeyEvent.VK_C || c == 'C') {
                    cerrarMenuPopup(menu);
                    ejecutarCerrar.run();
                }
            }
        });

        Runnable mostrarMenuEnBarra = () -> {
            if (zonaBarraTitulo != null && zonaBarraTitulo.isShowing()) {
                menu.show(zonaBarraTitulo, 12, zonaBarraTitulo.getHeight());
            } else {
                menu.show(ventana, 20, 36);
            }
            menu.requestFocusInWindow();
        };

        if (ventana instanceof RootPaneContainer rpc) {
            JRootPane root = rpc.getRootPane();
            root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, InputEvent.ALT_DOWN_MASK), "abrirMenuSistemaVentana");
            root.getActionMap().put("abrirMenuSistemaVentana", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    mostrarMenuEnBarra.run();
                }
            });
        }

        if (zonaBarraTitulo != null) {
            zonaBarraTitulo.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isRightMouseButton(e)) {
                        menu.show(zonaBarraTitulo, e.getX(), e.getY());
                        menu.requestFocusInWindow();
                    }
                }
            });
        }

        if (ventana instanceof RootPaneContainer rpc) {
            Container contentPane = rpc.getContentPane();
            contentPane.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isRightMouseButton(e)) {
                        Component destino = SwingUtilities.getDeepestComponentAt(contentPane, e.getX(), e.getY());
                        boolean tienePopupPropio = (destino instanceof JComponent jc && jc.getComponentPopupMenu() != null);
                        if (destino == null || tienePopupPropio || destino instanceof JTextComponent || destino instanceof JTextField) {
                            return;
                        }
                        menu.show(contentPane, e.getX(), e.getY());
                        menu.requestFocusInWindow();
                    }
                }
            });
        }
    }

    private static void cerrarMenuPopup(JPopupMenu menu) {
        MenuSelectionManager.defaultManager().clearSelectedPath();
        menu.setVisible(false);
    }

    public static void aplicarBarraTitulo3D(JDialog dialogo, String titulo, Runnable accionCerrar) {
        aplicarBarraTitulo3D(dialogo, titulo, accionCerrar, true);
    }

    public static void aplicarBarraTitulo3D(JDialog dialogo, String titulo, Runnable accionCerrar, boolean mostrarMinMax) {
        if (dialogo == null) {
            return;
        }

        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        dialogo.setUndecorated(true);
        aplicarIcono(dialogo);

        final boolean[] maximizado = {false};
        final Rectangle[] boundsNormales = {null};

        Runnable actualizarForma = () -> {
            try {
                if (maximizado[0]) {
                    dialogo.setShape(null);
                } else {
                    dialogo.setShape(new RoundRectangle2D.Double(
                            0, 0, dialogo.getWidth(), dialogo.getHeight(), 16, 16
                    ));
                }
            } catch (UnsupportedOperationException ignored) {
            }
        };

        dialogo.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                actualizarForma.run();
            }
        });

        dialogo.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaDialogo");
        dialogo.getRootPane().getActionMap().put("alternarTemaDialogo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                TemaEcosistemaUtil.alternarTema();
            }
        });

        Container contenidoOriginal = dialogo.getContentPane();
        JPanel contenedorRaiz = new JPanel(new BorderLayout());
        contenedorRaiz.setBorder(BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1));

        JPanel barra = new JPanel(new BorderLayout());
        barra.putClientProperty("noTema", Boolean.TRUE);
        barra.setPreferredSize(new Dimension(0, 36));
        barra.setBackground(TemaEcosistemaUtil.fondoBarraTitulo());
        barra.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, TemaEcosistemaUtil.bordeSutil()));

        JPanel izq = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        izq.setOpaque(false);
        Image ico = obtenerIconoAplicacion();
        if (ico != null) {
            izq.add(new JLabel(new ImageIcon(ico.getScaledInstance(17, 17, Image.SCALE_SMOOTH))));
        }
        String textoTitulo = (titulo != null) ? titulo : dialogo.getTitle();
        JLabel lblTitulo = new JLabel(textoTitulo);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTitulo.setForeground(TemaEcosistemaUtil.textoBarraTitulo());
        izq.add(lblTitulo);
        barra.add(izq, BorderLayout.WEST);

        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 3));
        der.setOpaque(false);

        Runnable toggleMaximizar = () -> {
            if (!mostrarMinMax) {
                return;
            }
            if (!maximizado[0]) {
                boundsNormales[0] = dialogo.getBounds();
                Rectangle areaUtil = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                dialogo.setBounds(areaUtil);
                maximizado[0] = true;
            } else {
                if (boundsNormales[0] != null) {
                    dialogo.setBounds(boundsNormales[0]);
                }
                maximizado[0] = false;
            }
            actualizarForma.run();
            refrescarVentana(dialogo);
        };

        JButton btnMin = crearBotonSemaforo3D("MIN", "Minimizar");
        btnMin.addActionListener(e -> minimizarVentanaConSoporteLogin(dialogo, textoTitulo, mostrarMinMax));

        JButton btnMax = crearBotonSemaforo3D("MAX", "Maximizar / Restaurar");
        btnMax.addActionListener(e -> toggleMaximizar.run());

        JButton btnCerrar = crearBotonSemaforo3D("CLOSE", "Cerrar (ESC)");
        btnCerrar.addActionListener(e -> cerrarVentanaConSoporteLogin(dialogo, accionCerrar));

        if (mostrarMinMax) {
            der.add(btnMin);
            der.add(btnMax);
        }
        der.add(btnCerrar);
        barra.add(der, BorderLayout.EAST);

        final Point[] dragStart = {null};
        barra.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStart[0] = e.getPoint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (mostrarMinMax && e.getClickCount() == 2) {
                    toggleMaximizar.run();
                }
            }
        });
        barra.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragStart[0] != null && !maximizado[0]) {
                    Point loc = dialogo.getLocation();
                    dialogo.setLocation(loc.x + e.getX() - dragStart[0].x, loc.y + e.getY() - dragStart[0].y);
                }
            }
        });

        Runnable syncTemaBarra = () -> {
            contenedorRaiz.setBorder(BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1));
            barra.setBackground(TemaEcosistemaUtil.fondoBarraTitulo());
            barra.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, TemaEcosistemaUtil.bordeSutil()));
            lblTitulo.setForeground(TemaEcosistemaUtil.textoBarraTitulo());
            barra.repaint();
        };
        TemaEcosistemaUtil.registrarOyente(syncTemaBarra);
        dialogo.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                TemaEcosistemaUtil.removerOyente(syncTemaBarra);
                FrmLogin loginActivo = buscarFrmLoginActivo();
                if (loginActivo != null && !(dialogo instanceof FrmLogin)) {
                    loginActivo.notificarVentanaCerrada(dialogo);
                }
            }
        });

        contenedorRaiz.add(barra, BorderLayout.NORTH);
        contenedorRaiz.add(contenidoOriginal, BorderLayout.CENTER);
        dialogo.setContentPane(contenedorRaiz);
        habilitarMenuSistemaTecladoYMouse(dialogo, barra, accionCerrar, mostrarMinMax);
        actualizarForma.run();
    }

    public static JButton crearBoton3D(String texto, boolean primario, int radio) {
        return crearBoton3D(texto, null, primario, radio);
    }

    public static JButton crearBoton3D(String texto, Color colorPersonalizado, boolean primario, int radio) {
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
                        : (primario ? TemaEcosistemaUtil.acentoPrimario() : TemaEcosistemaUtil.acentoSecundario());
                Color baseHover = (colorPersonalizado != null)
                        ? aclararColor(colorPersonalizado, 22)
                        : (primario ? TemaEcosistemaUtil.acentoPrimarioHover() : aclararColor(TemaEcosistemaUtil.acentoSecundario(), 22));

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
                Color topColor = presionado ? oscurecerColor(base, 14) : aclararColor(base, 24 + brilloExtra);
                Color bottomColor = presionado ? aclararColor(base, 10) : oscurecerColor(base, 20);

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

                g2.setColor(habilitado ? getForeground() : new Color(220, 220, 220, 160));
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
        configurarEnterYRepintadoPorFoco(btn);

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

    private static JButton crearBotonSemaforo3D(String tipo, String tooltip) {
        final float[] prog = {0f};
        final boolean[] hover = {false};

        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

                int w = getWidth();
                int h = getHeight();
                boolean presionado = getModel().isArmed() && getModel().isPressed();
                float f = Math.max(prog[0], isFocusOwner() ? 0.85f : 0f);

                Color cBase = "MIN".equals(tipo) ? new Color(245, 158, 11)
                        : "MAX".equals(tipo) ? new Color(16, 185, 129)
                        : new Color(239, 68, 68);
                Color cHover = "MIN".equals(tipo) ? new Color(251, 191, 36)
                        : "MAX".equals(tipo) ? new Color(52, 211, 153)
                        : new Color(220, 38, 38);

                Color cuerpo = mezclarColor(cBase, cHover, f);
                int offY = presionado ? 2 : Math.round(1f * (1f - f));
                int d = Math.min(w, h) - 4;
                int x = (w - d) / 2;
                int y = ((h - d) / 2) + offY - 1;

                if (!presionado) {
                    g2.setColor(new Color(0, 0, 0, 85 + Math.round(40f * f)));
                    g2.fillOval(x, y + 2, d, d);
                }

                Color top = aclararColor(cuerpo, 30);
                Color bot = oscurecerColor(cuerpo, 28);
                g2.setPaint(new GradientPaint(x, y, top, x, y + d, bot));
                g2.fillOval(x, y, d, d);

                g2.setColor(new Color(255, 255, 255, isFocusOwner() ? 225 : 115));
                g2.drawOval(x, y, d - 1, d - 1);

                g2.setColor("MIN".equals(tipo) ? new Color(31, 41, 55) : Color.WHITE);
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = w / 2;
                int cy = y + (d / 2);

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

        btn.setPreferredSize(new Dimension(28, 28));
        btn.setToolTipText(tooltip);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        Timer anim = new Timer(15, e -> {
            if (hover[0] && prog[0] < 1f) {
                prog[0] = Math.min(1f, prog[0] + 0.18f);
                btn.repaint();
            } else if (!hover[0] && prog[0] > 0f) {
                prog[0] = Math.max(0f, prog[0] - 0.18f);
                btn.repaint();
            } else {
                ((Timer) e.getSource()).stop();
            }
        });
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover[0] = true;
                anim.start();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover[0] = false;
                anim.start();
            }
        });
        configurarEnterYRepintadoPorFoco(btn);

        return btn;
    }

    private static void configurarEnterYRepintadoPorFoco(JButton btn) {
        btn.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "pressed");
        btn.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0, true), "released");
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
    }

    public static Color mezclarColor(Color c1, Color c2, float t) {
        int r = (int) (c1.getRed() + (c2.getRed() - c1.getRed()) * t);
        int g = (int) (c1.getGreen() + (c2.getGreen() - c1.getGreen()) * t);
        int b = (int) (c1.getBlue() + (c2.getBlue() - c1.getBlue()) * t);
        return new Color(r, g, b);
    }

    public static Color aclararColor(Color c, int delta) {
        return new Color(
                Math.min(255, c.getRed() + delta),
                Math.min(255, c.getGreen() + delta),
                Math.min(255, c.getBlue() + delta),
                c.getAlpha()
        );
    }

    public static Color oscurecerColor(Color c, int delta) {
        return new Color(
                Math.max(0, c.getRed() - delta),
                Math.max(0, c.getGreen() - delta),
                Math.max(0, c.getBlue() - delta),
                c.getAlpha()
        );
    }
}