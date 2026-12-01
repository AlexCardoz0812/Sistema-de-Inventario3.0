package com.inventario.app.vistas;

import com.inventario.app.dao.UsuarioDAO;
import com.inventario.app.modelos.Usuario;
import com.inventario.app.servicio.InventarioService;
import com.inventario.app.utilidades.SeguridadUtil;
import com.inventario.app.utilidades.SesionUsuario;
import com.inventario.app.utilidades.TemaEcosistemaUtil;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Polygon;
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
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

public class FrmLogin extends JDialog {

    private static final String VERSION_APP = "v3.0.0";
    private static final String CARTA_CREDENCIALES = "CREDENCIALES";
    private static final String CARTA_MARCA_3D = "MARCA_3D";

    public static final String MOD_CATALOGO = "CATALOGO";
    public static final String MOD_GESTION_PRODUCTOS = "GESTION_PRODUCTOS";
    public static final String MOD_MOVIMIENTOS_STOCK = "MOVIMIENTOS_STOCK";
    public static final String MOD_KARDEX = "KARDEX";
    public static final String MOD_IMPORTAR_CSV = "IMPORTAR_CSV";
    public static final String MOD_USUARIOS = "USUARIOS";

    private static final int ANCHO_RECUADRO = 370;
    private static final int ALTO_RECUADRO = 380;
    private static final int ALTO_BARRA = 38;
    private static final int ALTO_PIE = 22;
    private static final int ANCHO_VENTANA = ANCHO_RECUADRO + 24;
    private static final int ALTO_VENTANA = ALTO_BARRA + ALTO_RECUADRO + ALTO_PIE + 18;

    private JTextField txtUsuario;
    private JPasswordField txtPassword;
    private JButton btnIngresar;
    private JButton btnRegistrarse;
    private JButton btnCambiarTema;
    private JButton btnRayitasMenu;

    private JPanel panelRaiz;
    private JPanel barraSuperior;
    private JPanel contenedorSur;
    private JPanel barraMinimizadasLogin;
    private JPanel panelPie;

    private CardLayout layoutRecuadro;
    private JPanel recuadroCentral;
    private JPanel panelCredenciales;
    private JLayeredPane capaMarca3D;
    private JPanel lienzoLogo3D;
    private JPanel cajonMenuDeslizable;
    private JPanel listaOpcionesMenu;

    private final List<JButton> botonesMenuActuales = new ArrayList<>();
    private final List<Window> ventanasHijasActivas = new ArrayList<>();
    private final Map<Window, JButton> ventanasMinimizadas = new LinkedHashMap<>();
    private final Map<Window, String> titulosVentanasMinimizadas = new LinkedHashMap<>();
    private final Map<Window, Runnable> callbacksRestaurar = new LinkedHashMap<>();

    private boolean menuAbierto = false;
    private float progresoDeslizamiento = 0f;
    private Timer timerDeslizamientoMenu;

    private JLabel lblTituloBarra;
    private JLabel lblEncabezadoAcceso;
    private JLabel lblEtiquetaUsuario;
    private JLabel lblEtiquetaPassword;
    private JLabel lblVersion;

    private Usuario usuarioAutenticado;

    private boolean maximizado = false;
    private Rectangle boundsNormales = null;
    private Timer timerAnimacionLogo;
    private boolean selectorVentanasAbierto = false;

    private final Runnable listenerTema = this::aplicarTemaActual;

    public FrmLogin() {
        super(crearFrameSoporte(), "Sistema de Gestión de Inventario", false);
        configurarVentana();
        setLocationRelativeTo(null);
        SeguridadUtil.configurarNavegacionVertical(txtUsuario, txtPassword, btnIngresar, btnRegistrarse);
        TemaEcosistemaUtil.registrarOyente(listenerTema);
        aplicarTemaActual();
    }

    private static JFrame crearFrameSoporte() {
        JFrame soporte = new JFrame("Sistema de Gestión de Inventario");
        SeguridadUtil.aplicarIcono(soporte);
        soporte.setUndecorated(true);
        soporte.setSize(1, 1);
        soporte.setLocation(-4000, -4000);
        soporte.setVisible(true);
        return soporte;
    }

    private JFrame obtenerOwnerJFrame() {
        return (getOwner() instanceof JFrame jf) ? jf : null;
    }

    public boolean tieneVentanasAbiertasOMinimizadas() {
        ventanasHijasActivas.removeIf(w -> w == null || !w.isDisplayable());
        for (Window w : ventanasHijasActivas) {
            if (w.isShowing() || ventanasMinimizadas.containsKey(w)) {
                return true;
            }
        }
        return !ventanasMinimizadas.isEmpty();
    }

    private void ajustarAlturaVentanaMaster() {
        if (maximizado) {
            return;
        }
        int totalChips = ventanasMinimizadas.size();
        int filasChips = totalChips > 0 ? (int) Math.ceil(totalChips / 3.0) : 0;
        int altoChips = (barraMinimizadasLogin != null && barraMinimizadasLogin.isVisible() && filasChips > 0)
                ? (filasChips * 28 + 4)
                : 0;

        int margenInferior = 6;
        int altoSur = altoChips + ALTO_PIE + margenInferior;
        int alturaDeseada = ALTO_BARRA + 12 + ALTO_RECUADRO + altoSur;

        Rectangle maxBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int espacioDisponibleAbajo = (maxBounds.y + maxBounds.height) - getY();
        int alturaLimite = Math.min(maxBounds.height, Math.max(ALTO_VENTANA, espacioDisponibleAbajo));
        int alturaFinal = Math.min(alturaDeseada, alturaLimite);

        Dimension dimFijaRecuadro = new Dimension(ANCHO_RECUADRO, ALTO_RECUADRO);
        if (recuadroCentral != null) {
            recuadroCentral.setPreferredSize(dimFijaRecuadro);
            recuadroCentral.setMinimumSize(dimFijaRecuadro);
            recuadroCentral.setMaximumSize(dimFijaRecuadro);
        }
        if (capaMarca3D != null) {
            capaMarca3D.setPreferredSize(dimFijaRecuadro);
            capaMarca3D.setMinimumSize(dimFijaRecuadro);
            capaMarca3D.setMaximumSize(dimFijaRecuadro);
            capaMarca3D.setBounds(0, 0, ANCHO_RECUADRO, ALTO_RECUADRO);
            if (lienzoLogo3D != null) {
                lienzoLogo3D.setBounds(0, 0, ANCHO_RECUADRO, ALTO_RECUADRO);
            }
            posicionarCajonMenu(ANCHO_RECUADRO, ALTO_RECUADRO);
        }

        if (barraMinimizadasLogin != null && altoChips > 0) {
            barraMinimizadasLogin.setPreferredSize(new Dimension(ANCHO_VENTANA - 16, altoChips));
        }
        if (panelPie != null) {
            panelPie.setPreferredSize(new Dimension(ANCHO_VENTANA, ALTO_PIE));
        }
        if (contenedorSur != null) {
            contenedorSur.setPreferredSize(new Dimension(ANCHO_VENTANA, altoSur));
        }

        if (getWidth() != ANCHO_VENTANA || getHeight() != alturaFinal) {
            setSize(ANCHO_VENTANA, alturaFinal);
            actualizarFormaVentana();
            revalidate();
            repaint();
        }
    }

    public void registrarVentanaAbierta(Window ventana, String titulo, Runnable alRestaurar) {
        if (ventana == null || ventana == this || ventana == getOwner()) {
            return;
        }
        if (!ventanasHijasActivas.contains(ventana)) {
            ventanasHijasActivas.add(ventana);
        }
        if (titulo != null && !titulo.isBlank()) {
            titulosVentanasMinimizadas.put(ventana, titulo.trim());
        }
        if (alRestaurar != null) {
            callbacksRestaurar.put(ventana, alRestaurar);
        }
        ajustarAlturaVentanaMaster();
        ocultarLoginParaVentanaActiva();
    }

    private void ocultarLoginParaVentanaActiva() {
        SwingUtilities.invokeLater(() -> {
            if (isVisible()) {
                setVisible(false);
            }
        });
    }

    private void mostrarLoginSiCorresponde() {
        SwingUtilities.invokeLater(() -> {
            if (!isDisplayable()) {
                return;
            }
            ajustarAlturaVentanaMaster();
            if (!isVisible()) {
                setVisible(true);
            }
            actualizarFormaVentana();
            toFront();
            requestFocusInWindow();
        });
    }

    private void restaurarLoginDesdeMinimizado() {
        SwingUtilities.invokeLater(() -> {
            if (!isDisplayable()) {
                return;
            }
            Window owner = getOwner();
            if (owner instanceof Frame ownerFrame) {
                if ((ownerFrame.getExtendedState() & Frame.ICONIFIED) != 0) {
                    ownerFrame.setExtendedState(ownerFrame.getExtendedState() & ~Frame.ICONIFIED);
                }
                if (!ownerFrame.isVisible()) {
                    ownerFrame.setVisible(true);
                }
            }
            ajustarAlturaVentanaMaster();
            if (!isVisible()) {
                setVisible(true);
            }
            actualizarFormaVentana();
            toFront();
            if (usuarioAutenticado != null && btnRayitasMenu != null) {
                btnRayitasMenu.requestFocusInWindow();
            } else if (txtUsuario != null) {
                txtUsuario.requestFocusInWindow();
            }
        });
    }

    private String abreviarTituloVentana(String titulo) {
        if (titulo == null || titulo.isBlank()) {
            return "Módulo";
        }
        String limpio = titulo.replace("— v3.0.0", "").trim().toLowerCase();
        if (limpio.contains("gestión de productos") || limpio.contains("gestion de productos")) {
            return "Prod.";
        }
        if (limpio.contains("movimientos de stock")) {
            return "Movs.";
        }
        if (limpio.contains("reportes") || limpio.contains("kárdex") || limpio.contains("kardex")) {
            return "Kárdex";
        }
        if (limpio.contains("importar") || limpio.contains("csv")) {
            return "CSV";
        }
        if (limpio.contains("usuarios") || limpio.contains("roles") || limpio.contains("master")) {
            return "Usuarios";
        }
        if (limpio.contains("catálogo") || limpio.contains("catalogo")) {
            return "Catálogo";
        }
        String[] partes = titulo.split("\\s+");
        String base = partes[0];
        return base.length() > 10 ? base.substring(0, 9) + "." : base;
    }

    private void refrescarBarraChips() {
        if (barraMinimizadasLogin == null) {
            return;
        }
        int totalChips = ventanasMinimizadas.size();
        boolean visible = totalChips > 0;
        barraMinimizadasLogin.setVisible(visible);

        if (visible) {
            int filas = (int) Math.ceil(totalChips / 3.0);
            int altoBarraChips = filas * 28 + 4;
            barraMinimizadasLogin.setPreferredSize(new Dimension(ANCHO_VENTANA - 16, altoBarraChips));
        }

        configurarTabulacionChips();
        ajustarAlturaVentanaMaster();

        barraMinimizadasLogin.revalidate();
        barraMinimizadasLogin.repaint();
        contenedorSur.revalidate();
        contenedorSur.repaint();
        panelRaiz.revalidate();
        panelRaiz.repaint();
    }

    private void configurarTabulacionChips() {
        List<JButton> chips = new ArrayList<>(ventanasMinimizadas.values());
        for (int i = 0; i < chips.size(); i++) {
            final int idx = i;
            JButton chip = chips.get(i);
            chip.setFocusable(true);
            chip.setRequestFocusEnabled(true);

            InputMap im = chip.getInputMap(JComponent.WHEN_FOCUSED);
            ActionMap am = chip.getActionMap();

            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0), "chipSiguienteTab");
            am.put("chipSiguienteTab", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (menuAbierto) {
                        enfocarPrimerBotonMenuSeguro();
                        return;
                    }
                    if (idx + 1 < chips.size()) {
                        chips.get(idx + 1).requestFocusInWindow();
                    } else if (btnRayitasMenu != null && btnRayitasMenu.isShowing()) {
                        btnRayitasMenu.requestFocusInWindow();
                    } else if (txtUsuario != null && txtUsuario.isShowing()) {
                        txtUsuario.requestFocusInWindow();
                    } else if (!chips.isEmpty()) {
                        chips.get(0).requestFocusInWindow();
                    }
                }
            });

            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.SHIFT_DOWN_MASK), "chipAnteriorTab");
            am.put("chipAnteriorTab", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (menuAbierto) {
                        enfocarPrimerBotonMenuSeguro();
                        return;
                    }
                    if (idx - 1 >= 0) {
                        chips.get(idx - 1).requestFocusInWindow();
                    } else if (btnRayitasMenu != null && btnRayitasMenu.isShowing()) {
                        btnRayitasMenu.requestFocusInWindow();
                    }
                }
            });

            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "chipFlechaDer");
            am.put("chipFlechaDer", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (menuAbierto) {
                        enfocarPrimerBotonMenuSeguro();
                        return;
                    }
                    chips.get((idx + 1) % chips.size()).requestFocusInWindow();
                }
            });

            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "chipFlechaIzq");
            am.put("chipFlechaIzq", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (menuAbierto) {
                        enfocarPrimerBotonMenuSeguro();
                        return;
                    }
                    chips.get((idx - 1 + chips.size()) % chips.size()).requestFocusInWindow();
                }
            });
        }
    }

    public void minimizarVentanaEnLogin(Window ventana, String titulo, Runnable alRestaurar) {
        if (ventana == null) {
            return;
        }
        String tituloSeguro = (titulo != null && !titulo.isBlank())
                ? titulo.trim()
                : titulosVentanasMinimizadas.getOrDefault(ventana, "Módulo");
        titulosVentanasMinimizadas.put(ventana, tituloSeguro);
        if (alRestaurar != null) {
            callbacksRestaurar.put(ventana, alRestaurar);
        }
        if (!ventanasHijasActivas.contains(ventana)) {
            ventanasHijasActivas.add(ventana);
        }

        if (barraMinimizadasLogin != null && !ventanasMinimizadas.containsKey(ventana)) {
            String etiquetaCorta = abreviarTituloVentana(tituloSeguro);
            JButton chip = SeguridadUtil.crearBoton3D(etiquetaCorta, false, 10);
            chip.setFont(new Font("Segoe UI", Font.BOLD, 10));
            chip.setMargin(new Insets(2, 6, 2, 6));
            chip.setPreferredSize(new Dimension(114, 24));
            chip.setMaximumSize(new Dimension(118, 24));
            chip.setToolTipText("Restaurar: " + tituloSeguro + " (Tab para navegar, Enter para abrir)");
            chip.addActionListener(e -> restaurarVentanaDesdeLogin(ventana, callbacksRestaurar.get(ventana)));

            ventanasMinimizadas.put(ventana, chip);
            barraMinimizadasLogin.add(chip);
            contenedorSur.setVisible(true);
            refrescarBarraChips();
        }

        if (ventana instanceof Frame frame) {
            try {
                frame.setShape(null);
            } catch (UnsupportedOperationException ignored) {
            }
            if ((frame.getExtendedState() & Frame.ICONIFIED) != 0) {
                frame.setExtendedState(frame.getExtendedState() & ~Frame.ICONIFIED);
            }
        }
        ventana.setVisible(false);
        mostrarLoginSiCorresponde();
        if (ventanasMinimizadas.containsKey(ventana)) {
            JButton chipActual = ventanasMinimizadas.get(ventana);
            SwingUtilities.invokeLater(chipActual::requestFocusInWindow);
        }
    }

    public void restaurarVentanaDesdeLogin(Window ventana, Runnable alRestaurar) {
        Runnable cb = (alRestaurar != null) ? alRestaurar : callbacksRestaurar.get(ventana);
        JButton chip = ventanasMinimizadas.remove(ventana);
        if (chip != null && barraMinimizadasLogin != null) {
            barraMinimizadasLogin.remove(chip);
            refrescarBarraChips();
        }
        if (ventana != null) {
            if (!ventanasHijasActivas.contains(ventana)) {
                ventanasHijasActivas.add(ventana);
            }
            if (ventana instanceof Frame frame && (frame.getExtendedState() & Frame.ICONIFIED) != 0) {
                frame.setExtendedState(frame.getExtendedState() & ~Frame.ICONIFIED);
            }
            setVisible(false);
            ventana.setVisible(true);
            ventana.toFront();
            if (cb != null) {
                cb.run();
            }
            ventana.requestFocus();
        }
    }

    public void notificarVentanaCerrada(Window ventana) {
        if (ventana == null) {
            return;
        }
        ventanasHijasActivas.remove(ventana);
        titulosVentanasMinimizadas.remove(ventana);
        callbacksRestaurar.remove(ventana);
        JButton chip = ventanasMinimizadas.remove(ventana);
        if (chip != null && barraMinimizadasLogin != null) {
            barraMinimizadasLogin.remove(chip);
        }
        refrescarBarraChips();
        mostrarLoginSiCorresponde();
    }

    private boolean esVentanaSensibleParaCierreMasivo(Window ventana) {
        if (ventana == null) {
            return false;
        }
        if (ventana instanceof DlgMovimientosStock
                || ventana instanceof DlgGestionProductos
                || ventana instanceof DlgGestionUsuarios) {
            return true;
        }
        String titulo = obtenerTituloVentana(ventana);
        if (titulo == null) {
            return false;
        }
        String lower = titulo.toLowerCase();
        return lower.contains("movimientos")
                || lower.contains("gestión de productos")
                || lower.contains("gestion de productos")
                || lower.contains("usuarios")
                || lower.contains("importar");
    }

    private void cerrarTodasLasVentanasConAdvertencia(JDialog selectorDialog, List<Window> disponibles) {
        if (disponibles == null || disponibles.isEmpty()) {
            return;
        }

        List<String> sensibles = new ArrayList<>();
        for (Window w : disponibles) {
            if (w != null && w.isDisplayable() && esVentanaSensibleParaCierreMasivo(w)) {
                String tit = titulosVentanasMinimizadas.getOrDefault(w, obtenerTituloVentana(w));
                sensibles.add(tit != null && !tit.isBlank() ? tit : w.getClass().getSimpleName());
            }
        }

        StringBuilder msg = new StringBuilder();
        msg.append("<html><body style='width: 360px; font-family: Segoe UI, sans-serif;'>");
        msg.append("<b>Advertencia de cierre masivo</b><br><br>");
        msg.append("Si cierra todas las ventanas abiertas o minimizadas, <b>cualquier trabajo pendiente o cambio no guardado en ellas se perderá</b>.");

        if (!sensibles.isEmpty()) {
            msg.append("<br><br><span style='color:#b91c1c;'><b>Ventanas críticas / con posible edición bloqueadas para revisión previa:</b></span><br>");
            for (String s : sensibles) {
                msg.append("• ").append(s).append("<br>");
            }
            msg.append("<br>Se cerrarán primero las ventanas de consulta no sensibles y estas quedarán activas para que las revises.");
        }
        msg.append("<br><br>¿Desea continuar?</body></html>");

        int resp = JOptionPane.showConfirmDialog(
                selectorDialog,
                msg.toString(),
                "Confirmar Cierre de Ventanas",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (resp != JOptionPane.YES_OPTION) {
            return;
        }

        List<Window> copia = new ArrayList<>(disponibles);
        boolean quedoAlgunaBloqueada = false;

        for (Window w : copia) {
            if (w == null || !w.isDisplayable()) {
                continue;
            }
            if (esVentanaSensibleParaCierreMasivo(w)) {
                quedoAlgunaBloqueada = true;
                continue;
            }
            w.dispose();
            notificarVentanaCerrada(w);
        }

        if (quedoAlgunaBloqueada) {
            JOptionPane.showMessageDialog(
                    selectorDialog,
                    "Las ventanas sensibles/operativas permanecen bloqueadas y disponibles para que revises su estado antes de cerrarlas.",
                    "Revisión Requerida",
                    JOptionPane.INFORMATION_MESSAGE
            );
            selectorDialog.dispose();
            abrirSelectorVentanasEmergente();
        } else {
            selectorDialog.dispose();
            mostrarLoginSiCorresponde();
        }
    }

    private void abrirSelectorVentanasEmergente() {
        if (selectorVentanasAbierto) {
            return;
        }
        List<Window> disponibles = new ArrayList<>();
        List<String> etiquetas = new ArrayList<>();

        for (Map.Entry<Window, String> entry : titulosVentanasMinimizadas.entrySet()) {
            Window w = entry.getKey();
            if (w != null && w.isDisplayable()) {
                disponibles.add(w);
                String marca = esVentanaSensibleParaCierreMasivo(w) ? " [Protegida]" : "";
                etiquetas.add("[Min]" + marca + " " + entry.getValue());
            }
        }

        for (Window w : ventanasHijasActivas) {
            if (w == null || !w.isDisplayable() || disponibles.contains(w)) {
                continue;
            }
            String tit = obtenerTituloVentana(w);
            if (tit != null && !tit.isBlank()) {
                disponibles.add(w);
                String marca = esVentanaSensibleParaCierreMasivo(w) ? " [Protegida]" : "";
                etiquetas.add("[Abierta]" + marca + " " + tit);
            }
        }

        if (disponibles.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "No hay otras ventanas abiertas ni minimizadas en este momento.",
                    "Ventanas",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        selectorVentanasAbierto = true;
        JDialog dlg = new JDialog(this, "Ventanas Activas / Minimizadas", true);
        dlg.setUndecorated(true);
        SeguridadUtil.aplicarIcono(dlg);

        Font fuenteLista = new Font("Segoe UI", Font.BOLD, 12);
        FontMetrics fmLista = dlg.getFontMetrics(fuenteLista);
        int maxTextoPx = 260;
        for (String et : etiquetas) {
            maxTextoPx = Math.max(maxTextoPx, fmLista.stringWidth(et) + 56);
        }

        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int anchoCalculado = Math.min(Math.max(440, maxTextoPx + 48), (int) (pantalla.width * 0.90));
        int altoFilas = Math.min(etiquetas.size(), 8) * 32 + 135;
        int altoCalculado = Math.min(Math.max(210, altoFilas), (int) (pantalla.height * 0.80));

        dlg.setSize(anchoCalculado, altoCalculado);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(8, 8));
        SeguridadUtil.vincularCierreConEsc(dlg, dlg.getRootPane());

        JPanel raiz = new JPanel(new BorderLayout(6, 6));
        raiz.setBackground(TemaEcosistemaUtil.fondoPrincipal());
        raiz.setBorder(BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1));
        dlg.setContentPane(raiz);

        JLabel guia = new JLabel("Flechas / Tab para elegir • Enter para abrir • Alt+B/T/R • Esc para salir");
        guia.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        guia.setForeground(TemaEcosistemaUtil.textoSecundario());
        guia.setBorder(BorderFactory.createEmptyBorder(8, 12, 0, 12));
        raiz.add(guia, BorderLayout.NORTH);

        DefaultListModel<String> modelo = new DefaultListModel<>();
        for (String et : etiquetas) {
            modelo.addElement(et);
        }

        JList<String> lista = new JList<>(modelo);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setSelectedIndex(0);
        lista.setFont(fuenteLista);
        lista.setBackground(TemaEcosistemaUtil.fondoInput());
        lista.setForeground(TemaEcosistemaUtil.textoPrincipal());
        lista.setSelectionBackground(TemaEcosistemaUtil.acentoPrimario());
        lista.setSelectionForeground(Color.WHITE);
        lista.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel c = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                c.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
                if (!isSelected && index >= 0 && index < disponibles.size()
                        && esVentanaSensibleParaCierreMasivo(disponibles.get(index))) {
                    c.setForeground(TemaEcosistemaUtil.isModoOscuro()
                            ? new Color(251, 191, 36)
                            : new Color(180, 83, 9));
                }
                return c;
            }
        });

        Runnable activarSeleccion = () -> {
            int sel = lista.getSelectedIndex();
            if (sel >= 0 && sel < disponibles.size()) {
                Window objetivo = disponibles.get(sel);
                dlg.dispose();
                if (ventanasMinimizadas.containsKey(objetivo)) {
                    restaurarVentanaDesdeLogin(objetivo, callbacksRestaurar.get(objetivo));
                } else {
                    if (objetivo instanceof Frame f && (f.getExtendedState() & Frame.ICONIFIED) != 0) {
                        f.setExtendedState(f.getExtendedState() & ~Frame.ICONIFIED);
                    }
                    setVisible(false);
                    objetivo.setVisible(true);
                    objetivo.toFront();
                    objetivo.requestFocus();
                }
            }
        };

        lista.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    activarSeleccion.run();
                }
            }
        });

        lista.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    e.consume();
                    activarSeleccion.run();
                } else if (e.getKeyCode() == KeyEvent.VK_TAB) {
                    e.consume();
                    int total = modelo.getSize();
                    if (total > 0) {
                        int actual = Math.max(0, lista.getSelectedIndex());
                        int sig = e.isShiftDown()
                                ? (actual - 1 + total) % total
                                : (actual + 1) % total;
                        lista.setSelectedIndex(sig);
                        lista.ensureIndexIsVisible(sig);
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(lista);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1));
        JPanel centro = new JPanel(new BorderLayout());
        centro.setOpaque(false);
        centro.setBorder(BorderFactory.createEmptyBorder(2, 12, 4, 12));
        centro.add(scroll, BorderLayout.CENTER);
        raiz.add(centro, BorderLayout.CENTER);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        pie.setOpaque(false);

        JButton btnAbrir = SeguridadUtil.crearBoton3D("Abrir", true, 12);
        btnAbrir.setPreferredSize(new Dimension(92, 34));
        btnAbrir.setMnemonic(KeyEvent.VK_B);
        btnAbrir.setDisplayedMnemonicIndex(1);
        btnAbrir.setToolTipText("Presione ALT + B o ENTER para abrir la ventana seleccionada");
        btnAbrir.addActionListener(e -> activarSeleccion.run());

        JButton btnCerrarTodas = SeguridadUtil.crearBoton3D("Cerrar todas", new Color(220, 38, 38), true, 12);
        btnCerrarTodas.setPreferredSize(new Dimension(126, 34));
        btnCerrarTodas.setMnemonic(KeyEvent.VK_T);
        btnCerrarTodas.setDisplayedMnemonicIndex(7);
        btnCerrarTodas.setToolTipText("Presione ALT + T para cerrar todas las ventanas no protegidas");
        btnCerrarTodas.addActionListener(e -> cerrarTodasLasVentanasConAdvertencia(dlg, disponibles));

        JButton btnCerrar = SeguridadUtil.crearBoton3D("Cerrar", false, 12);
        btnCerrar.setPreferredSize(new Dimension(92, 34));
        btnCerrar.setMnemonic(KeyEvent.VK_R);
        btnCerrar.setDisplayedMnemonicIndex(2);
        btnCerrar.setToolTipText("Presione ALT + R o ESC para cerrar este selector");
        btnCerrar.addActionListener(e -> dlg.dispose());

        pie.add(btnAbrir);
        pie.add(btnCerrarTodas);
        pie.add(btnCerrar);
        SeguridadUtil.habilitarNavegacionFlechas(pie);
        raiz.add(pie, BorderLayout.SOUTH);

        SeguridadUtil.aplicarBarraTitulo3D(dlg, "Ventanas Activas / Minimizadas", dlg::dispose);
        dlg.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                SwingUtilities.invokeLater(lista::requestFocusInWindow);
            }

            @Override
            public void windowClosed(WindowEvent e) {
                selectorVentanasAbierto = false;
            }
        });
        dlg.setVisible(true);
    }

    private String obtenerTituloVentana(Window w) {
        if (w instanceof JDialog d) {
            return d.getTitle();
        }
        if (w instanceof Frame f) {
            return f.getTitle();
        }
        return null;
    }

    private void mostrarMenuVentanaAltEspacio() {
        if (!isShowing()) {
            return;
        }
        JPopupMenu menuVentana = new JPopupMenu();
        menuVentana.setBackground(TemaEcosistemaUtil.fondoPanelLateral());
        menuVentana.setForeground(TemaEcosistemaUtil.textoPrincipal());
        menuVentana.setBorder(BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1));

        JMenuItem itemMin = new JMenuItem("Minimizar");
        itemMin.setMnemonic(KeyEvent.VK_N);
        itemMin.addActionListener(e -> minimizarVentanaLogin());

        JMenuItem itemMax = new JMenuItem(maximizado ? "Restaurar tamaño" : "Maximizar");
        itemMax.setMnemonic(KeyEvent.VK_X);
        itemMax.addActionListener(e -> alternarMaximizado());

        JMenuItem itemCerrar = new JMenuItem("Cerrar");
        itemCerrar.setMnemonic(KeyEvent.VK_C);
        itemCerrar.addActionListener(e -> confirmarSalidaSistema());

        menuVentana.add(itemMin);
        menuVentana.add(itemMax);
        if (tieneVentanasAbiertasOMinimizadas()) {
            JMenuItem itemVentanas = new JMenuItem("Ventanas activas / minimizadas...");
            itemVentanas.setMnemonic(KeyEvent.VK_V);
            itemVentanas.addActionListener(e -> abrirSelectorVentanasEmergente());
            menuVentana.addSeparator();
            menuVentana.add(itemVentanas);
        }
        menuVentana.addSeparator();
        menuVentana.add(itemCerrar);

        Component ancla = (barraSuperior != null && barraSuperior.isShowing()) ? barraSuperior : getRootPane();
        menuVentana.show(ancla, 12, Math.min(ALTO_BARRA, ancla.getHeight()));
        SwingUtilities.invokeLater(menuVentana::requestFocusInWindow);
    }

    private void minimizarVentanaLogin() {
        Window owner = getOwner();
        SwingUtilities.invokeLater(() -> {
            try {
                setShape(null);
            } catch (UnsupportedOperationException ignored) {
            }
            if (owner instanceof Frame ownerFrame) {
                try {
                    ownerFrame.setShape(null);
                } catch (UnsupportedOperationException ignored) {
                }
                if (ownerFrame.getX() < -1000 || ownerFrame.getY() < -1000) {
                    ownerFrame.setLocation(120, 120);
                }
                if (!ownerFrame.isVisible()) {
                    ownerFrame.setVisible(true);
                }
                setVisible(false);
                ownerFrame.setExtendedState(ownerFrame.getExtendedState() | Frame.ICONIFIED);
            } else {
                setVisible(false);
            }
        });
    }

    private void configurarVentana() {
        UIManager.put("Button.defaultButtonFollowsFocus", Boolean.TRUE);
        setUndecorated(true);
        SeguridadUtil.aplicarIcono(this);
        setSize(ANCHO_VENTANA, ALTO_VENTANA);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        actualizarFormaVentana();

        if (getOwner() instanceof Frame ownerFrame) {
            ownerFrame.addWindowStateListener(e -> {
                boolean antesIconificado = (e.getOldState() & Frame.ICONIFIED) != 0;
                boolean ahoraIconificado = (e.getNewState() & Frame.ICONIFIED) != 0;
                if (antesIconificado && !ahoraIconificado) {
                    if (tieneVentanasAbiertasOMinimizadas()) {
                        abrirSelectorVentanasEmergente();
                    } else {
                        restaurarLoginDesdeMinimizado();
                    }
                }
            });
            ownerFrame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowActivated(WindowEvent e) {
                    if ((ownerFrame.getExtendedState() & Frame.ICONIFIED) == 0
                            && !isVisible()
                            && !tieneVentanasAbiertasOMinimizadas()) {
                        restaurarLoginDesdeMinimizado();
                    }
                }
            });
        }

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (usuarioAutenticado == null && txtUsuario != null) {
                    txtUsuario.requestFocusInWindow();
                }
            }

            @Override
            public void windowActivated(WindowEvent e) {
                if (menuAbierto && !botonesMenuActuales.isEmpty()) {
                    SwingUtilities.invokeLater(() -> enfocarPrimerBotonMenuSeguro());
                } else if (isVisible() && usuarioAutenticado == null && txtUsuario != null && txtUsuario.getText().isEmpty()) {
                    txtUsuario.requestFocusInWindow();
                }
            }

            @Override
            public void windowClosing(WindowEvent e) {
                confirmarSalidaSistema();
            }
        });

        registrarAtajosTeclado();

        panelRaiz = new JPanel(new BorderLayout(0, 0));
        setContentPane(panelRaiz);

        barraSuperior = crearBarraSuperior();
        panelRaiz.add(barraSuperior, BorderLayout.NORTH);

        panelRaiz.add(crearPanelCentroRecuadro(), BorderLayout.CENTER);

        contenedorSur = new JPanel(new BorderLayout(0, 2));
        contenedorSur.setOpaque(false);

        barraMinimizadasLogin = new JPanel(new GridLayout(0, 3, 6, 4));
        barraMinimizadasLogin.setOpaque(false);
        barraMinimizadasLogin.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        barraMinimizadasLogin.setVisible(false);
        contenedorSur.add(barraMinimizadasLogin, BorderLayout.NORTH);

        panelPie = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 2));
        panelPie.setPreferredSize(new Dimension(0, ALTO_PIE));
        lblVersion = new JLabel(VERSION_APP + " | © 2026 Alex Software", SwingConstants.CENTER);
        lblVersion.setFont(new Font("SansSerif", Font.PLAIN, 10));
        panelPie.add(lblVersion);
        contenedorSur.add(panelPie, BorderLayout.CENTER);

        panelRaiz.add(contenedorSur, BorderLayout.SOUTH);

        btnIngresar.addActionListener(e -> intentarLogin());
        btnRegistrarse.addActionListener(e -> abrirVentanaRegistroDirecto());
    }

    private void registrarAtajosTeclado() {
        InputMap im = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getRootPane().getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, InputEvent.ALT_DOWN_MASK), "menuSistemaAltEspacio");
        am.put("menuSistemaAltEspacio", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                mostrarMenuVentanaAltEspacio();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "confirmarSalida");
        am.put("confirmarSalida", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (menuAbierto) {
                    animarMenuLateral(false);
                } else {
                    confirmarSalidaSistema();
                }
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK), "alternarTemaLogin");
        am.put("alternarTemaLogin", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                TemaEcosistemaUtil.alternarTema();
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_M, InputEvent.ALT_DOWN_MASK), "alternarMenuTeclado");
        am.put("alternarMenuTeclado", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (usuarioAutenticado != null) {
                    animarMenuLateral(!menuAbierto);
                }
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.CTRL_DOWN_MASK), "selectorVentanasCtrlTab");
        am.put("selectorVentanasCtrlTab", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!menuAbierto) {
                    abrirSelectorVentanasEmergente();
                }
            }
        });

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0), "tabHaciaChipsSiExisten");
        am.put("tabHaciaChipsSiExisten", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (menuAbierto && !botonesMenuActuales.isEmpty()) {
                    Component focoActual = getMostRecentFocusOwner();
                    if (!(focoActual instanceof JButton b && botonesMenuActuales.contains(b))) {
                        enfocarPrimerBotonMenuSeguro();
                    }
                    return;
                }
                if (!ventanasMinimizadas.isEmpty() && barraMinimizadasLogin != null && barraMinimizadasLogin.isVisible()) {
                    Component focoActual = getMostRecentFocusOwner();
                    boolean yaEnChip = focoActual instanceof JButton b && ventanasMinimizadas.containsValue(b);
                    if (!yaEnChip) {
                        ventanasMinimizadas.values().iterator().next().requestFocusInWindow();
                        return;
                    }
                }
                if (e.getSource() instanceof Component c) {
                    c.transferFocus();
                }
            }
        });
    }

    private JPanel crearPanelCentroRecuadro() {
        JPanel contenedor = new JPanel(new GridBagLayout());
        contenedor.setOpaque(false);
        contenedor.setBorder(BorderFactory.createEmptyBorder(8, 8, 2, 8));

        Dimension tamRecuadro = new Dimension(ANCHO_RECUADRO, ALTO_RECUADRO);

        layoutRecuadro = new CardLayout();
        recuadroCentral = new JPanel(layoutRecuadro) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
                Color base = TemaEcosistemaUtil.fondoPanelLateral();

                g2.setColor(new Color(0, 0, 0, oscuro ? 95 : 32));
                g2.fillRoundRect(2, 4, w - 4, h - 4, 22, 22);

                g2.setPaint(new GradientPaint(
                        0, 0, aclararColor(base, oscuro ? 10 : 4),
                        0, h - 4, oscurecerColor(base, oscuro ? 6 : 6)
                ));
                g2.fillRoundRect(1, 0, w - 2, h - 4, 22, 22);

                g2.setColor(new Color(255, 255, 255, oscuro ? 28 : 150));
                g2.drawRoundRect(1, 0, w - 3, h - 5, 22, 22);

                g2.dispose();
            }
        };
        recuadroCentral.setOpaque(false);
        recuadroCentral.setPreferredSize(tamRecuadro);
        recuadroCentral.setMinimumSize(tamRecuadro);
        recuadroCentral.setMaximumSize(tamRecuadro);

        panelCredenciales = crearContenidoCredenciales();
        panelCredenciales.setPreferredSize(tamRecuadro);
        panelCredenciales.setMinimumSize(tamRecuadro);
        panelCredenciales.setMaximumSize(tamRecuadro);

        capaMarca3D = crearCapaMarcaConMenuDeslizable(tamRecuadro);

        recuadroCentral.add(panelCredenciales, CARTA_CREDENCIALES);
        recuadroCentral.add(capaMarca3D, CARTA_MARCA_3D);
        layoutRecuadro.show(recuadroCentral, CARTA_CREDENCIALES);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.fill = GridBagConstraints.NONE;
        contenedor.add(recuadroCentral, gbc);
        return contenedor;
    }

    private JPanel crearContenidoCredenciales() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 22, 16, 22));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        lblEncabezadoAcceso = new JLabel("Acceso al Sistema", SwingConstants.CENTER);
        lblEncabezadoAcceso.setFont(new Font("Segoe UI", Font.BOLD, 19));
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 14, 0);
        panel.add(lblEncabezadoAcceso, gbc);

        lblEtiquetaUsuario = new JLabel("Usuario:");
        lblEtiquetaUsuario.setFont(new Font("Segoe UI", Font.BOLD, 12));
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 4, 0);
        panel.add(lblEtiquetaUsuario, gbc);

        txtUsuario = new JTextField();
        txtUsuario.setPreferredSize(new Dimension(0, 34));
        txtUsuario.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        ((AbstractDocument) txtUsuario.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr) throws BadLocationException {
                super.insertString(fb, offset, string != null ? string.toUpperCase() : null, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) throws BadLocationException {
                super.replace(fb, offset, length, text != null ? text.toUpperCase() : null, attrs);
            }
        });
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 10, 0);
        panel.add(txtUsuario, gbc);

        lblEtiquetaPassword = new JLabel("Contraseña:");
        lblEtiquetaPassword.setFont(new Font("Segoe UI", Font.BOLD, 12));
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 4, 0);
        panel.add(lblEtiquetaPassword, gbc);

        txtPassword = new JPasswordField();
        txtPassword.setPreferredSize(new Dimension(0, 34));
        txtPassword.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtPassword.addActionListener(e -> intentarLogin());
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 16, 0);
        panel.add(txtPassword, gbc);

        btnIngresar = SeguridadUtil.crearBoton3D("Ingresar", true, 15);
        btnIngresar.setPreferredSize(new Dimension(0, 40));
        btnIngresar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnIngresar.setMnemonic(KeyEvent.VK_I);
        btnIngresar.setDisplayedMnemonicIndex(0);
        btnIngresar.setToolTipText("Presione ALT + I o ENTER para ingresar");
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 8, 0);
        panel.add(btnIngresar, gbc);

        btnRegistrarse = SeguridadUtil.crearBoton3D("Crear usuario (Consulta)", false, 15);
        btnRegistrarse.setPreferredSize(new Dimension(0, 40));
        btnRegistrarse.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRegistrarse.setMnemonic(KeyEvent.VK_C);
        btnRegistrarse.setDisplayedMnemonicIndex(0);
        btnRegistrarse.setToolTipText("Presione ALT + C para crear una cuenta de consulta");
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 0, 0);
        panel.add(btnRegistrarse, gbc);

        return panel;
    }

    private JLayeredPane crearCapaMarcaConMenuDeslizable(Dimension tam) {
        JLayeredPane layered = new JLayeredPane();
        layered.setPreferredSize(tam);
        layered.setMinimumSize(tam);
        layered.setMaximumSize(tam);
        layered.setOpaque(false);

        lienzoLogo3D = crearLienzoLogo3D();
        lienzoLogo3D.setBounds(0, 0, tam.width, tam.height);
        layered.add(lienzoLogo3D, JLayeredPane.DEFAULT_LAYER);

        cajonMenuDeslizable = crearCajonMenuDeslizable(tam.width, tam.height);
        cajonMenuDeslizable.setBounds(-230, 46, 226, tam.height - 62);
        cajonMenuDeslizable.setVisible(false);
        layered.add(cajonMenuDeslizable, JLayeredPane.PALETTE_LAYER);

        btnRayitasMenu = crearBotonSoloRayitas();
        btnRayitasMenu.setBounds(14, 12, 28, 28);
        btnRayitasMenu.addActionListener(e -> animarMenuLateral(!menuAbierto));
        layered.add(btnRayitasMenu, JLayeredPane.MODAL_LAYER);

        layered.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int w = layered.getWidth();
                int h = layered.getHeight();
                lienzoLogo3D.setBounds(0, 0, w, h);
                posicionarCajonMenu(w, h);
            }
        });

        return layered;
    }

    private JPanel crearLienzoLogo3D() {
        JPanel tarjeta = new JPanel(new BorderLayout()) {
            private double anguloY = 0.45;
            private double fasePulso = 0.0;

            {
                timerAnimacionLogo = new Timer(16, e -> {
                    if (isShowing()) {
                        anguloY += 0.022;
                        fasePulso += 0.05;
                        repaint();
                    }
                });
                timerAnimacionLogo.start();
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
                float atenuacionLogo = 1f - (0.35f * progresoDeslizamiento);

                double cx = w / 2.0;
                double cy = (h / 2.0) - 22.0;
                double flotacion = Math.sin(fasePulso) * 5.0;

                int anchoSombra = (int) (130 - flotacion * 1.8);
                g2.setColor(new Color(0, 0, 0, Math.round((oscuro ? 75 : 32) * atenuacionLogo)));
                g2.fillOval((int) (cx - anchoSombra / 2.0), (int) (cy + 88), anchoSombra, 22);

                g2.setStroke(new BasicStroke(1.6f));
                g2.setColor(new Color(16, 185, 129, Math.round((oscuro ? 95 : 120) * atenuacionLogo)));
                g2.drawOval((int) (cx - 95), (int) (cy + 38), 190, 44);

                List<Object[]> carasRender = new ArrayList<>();
                Color azulBase = TemaEcosistemaUtil.acentoPrimario();
                Color verdeBase = new Color(16, 185, 129);
                Color cianBase = new Color(14, 165, 233);

                agregarCubo3D(carasRender, 0, 8 + flotacion, 0, 46, anguloY, azulBase, cx, cy, atenuacionLogo);
                agregarCubo3D(carasRender, -42, 34 + flotacion, 28, 26, anguloY, verdeBase, cx, cy, atenuacionLogo);
                agregarCubo3D(carasRender, 42, 34 + flotacion, -24, 26, anguloY, cianBase, cx, cy, atenuacionLogo);
                agregarCubo3D(carasRender, 0, -44 + flotacion, 0, 24, -anguloY * 1.4, verdeBase, cx, cy, atenuacionLogo);

                carasRender.sort((a, b) -> Double.compare((double) b[0], (double) a[0]));

                for (Object[] cara : carasRender) {
                    Polygon poly = (Polygon) cara[1];
                    Color colorCara = (Color) cara[2];
                    g2.setColor(colorCara);
                    g2.fillPolygon(poly);

                    g2.setStroke(new BasicStroke(1.2f));
                    g2.setColor(new Color(255, 255, 255, Math.round((oscuro ? 110 : 165) * atenuacionLogo)));
                    g2.drawPolygon(poly);
                }

                g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
                FontMetrics fm = g2.getFontMetrics();
                String titulo = "SISTEMA DE GESTIÓN DE INVENTARIO";
                Color colorTit = TemaEcosistemaUtil.textoPrincipal();
                g2.setColor(new Color(colorTit.getRed(), colorTit.getGreen(), colorTit.getBlue(), Math.round(255 * atenuacionLogo)));
                g2.drawString(titulo, (w - fm.stringWidth(titulo)) / 2, h - 46);

                String sub = (usuarioAutenticado != null)
                        ? "Sesión activa: " + usuarioAutenticado.getUsername().toUpperCase() + " (" + usuarioAutenticado.getRol().toUpperCase() + ")"
                        : "Gestión inteligente en tiempo real";
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                FontMetrics fmSub = g2.getFontMetrics();
                Color colorSub = TemaEcosistemaUtil.textoSecundario();
                g2.setColor(new Color(colorSub.getRed(), colorSub.getGreen(), colorSub.getBlue(), Math.round(255 * atenuacionLogo)));
                g2.drawString(sub, (w - fmSub.stringWidth(sub)) / 2, h - 25);

                g2.dispose();
            }

            private void agregarCubo3D(List<Object[]> lista, double ox, double oy, double oz,
                                       double tam, double rotY, Color colorBase, double cx, double cy, float alfaFactor) {
                double m = tam / 2.0;
                double[][] verticesLocales = {
                        {-m, -m, -m}, {m, -m, -m}, {m, m, -m}, {-m, m, -m},
                        {-m, -m,  m}, {m, -m,  m}, {m, m,  m}, {-m, m,  m}
                };

                double cosY = Math.cos(rotY);
                double sinY = Math.sin(rotY);
                double inclinacionX = 0.42;
                double cosX = Math.cos(inclinacionX);
                double sinX = Math.sin(inclinacionX);

                double[][] proy = new double[8][3];
                for (int i = 0; i < 8; i++) {
                    double x = verticesLocales[i][0] + ox;
                    double y = verticesLocales[i][1] + oy;
                    double z = verticesLocales[i][2] + oz;

                    double rx = x * cosY - z * sinY;
                    double rz = x * sinY + z * cosY;

                    double ry = y * cosX - rz * sinX;
                    double fz = y * sinX + rz * cosX;

                    double escala = 360.0 / (360.0 + fz);
                    proy[i][0] = cx + rx * escala;
                    proy[i][1] = cy + ry * escala;
                    proy[i][2] = fz;
                }

                int[][] caras = {
                        {0, 1, 2, 3},
                        {4, 5, 6, 7},
                        {0, 4, 7, 3},
                        {1, 5, 6, 2},
                        {0, 1, 5, 4},
                        {3, 2, 6, 7}
                };
                int[] luzCara = {-15, 18, -5, 10, 38, -32};

                for (int c = 0; c < caras.length; c++) {
                    int[] idx = caras[c];
                    Polygon poly = new Polygon();
                    double zProm = 0;
                    for (int v : idx) {
                        poly.addPoint((int) Math.round(proy[v][0]), (int) Math.round(proy[v][1]));
                        zProm += proy[v][2];
                    }
                    zProm /= 4.0;

                    Color tono = luzCara[c] >= 0
                            ? aclararColor(colorBase, luzCara[c])
                            : oscurecerColor(colorBase, -luzCara[c]);
                    int alphaFinal = Math.max(40, Math.min(230, Math.round(230 * alfaFactor)));
                    lista.add(new Object[]{zProm, poly, new Color(tono.getRed(), tono.getGreen(), tono.getBlue(), alphaFinal)});
                }
            }
        };
        tarjeta.setOpaque(false);
        return tarjeta;
    }

    private JButton crearBotonSoloRayitas() {
        final boolean[] hover = {false};

        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

                int w = getWidth();
                int h = getHeight();
                boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
                boolean enfocado = isFocusOwner();

                Color colorLinea = (hover[0] || menuAbierto || enfocado)
                        ? TemaEcosistemaUtil.acentoPrimario()
                        : (oscuro ? new Color(226, 232, 240, 210) : new Color(30, 41, 59, 210));

                g2.setColor(colorLinea);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                int cx = w / 2;
                int cy = h / 2;
                int mitadAncho = (hover[0] || menuAbierto || enfocado) ? 8 : 7;

                g2.drawLine(cx - mitadAncho, cy - 5, cx + mitadAncho, cy - 5);
                g2.drawLine(cx - mitadAncho, cy, cx + mitadAncho, cy);
                g2.drawLine(cx - mitadAncho, cy + 5, cx + mitadAncho, cy + 5);

                g2.dispose();
            }
        };

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover[0] = true;
                btn.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover[0] = false;
                btn.repaint();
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

        btn.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "activarRayitas");
        btn.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "activarRayitas");
        btn.getActionMap().put("activarRayitas", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                animarMenuLateral(!menuAbierto);
            }
        });

        btn.setToolTipText("Menú (Alt + M)");
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JPanel crearCajonMenuDeslizable(int anchoTotal, int altoTotal) {
        int anchoCajon = Math.min(232, anchoTotal - 24);
        int altoCajon = altoTotal - 60;

        JPanel cajon = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                boolean oscuro = TemaEcosistemaUtil.isModoOscuro();

                int alfaFondo = Math.round((oscuro ? 175 : 195) * progresoDeslizamiento);
                int alfaBorde = Math.round((oscuro ? 70 : 120) * progresoDeslizamiento);

                Color base = oscuro ? new Color(15, 23, 42, alfaFondo) : new Color(248, 250, 252, alfaFondo);
                g2.setColor(base);
                g2.fillRoundRect(0, 0, w, h, 16, 16);

                g2.setColor(new Color(255, 255, 255, alfaBorde));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);

                g2.dispose();
            }
        };
        cajon.setOpaque(false);
        cajon.setSize(anchoCajon, altoCajon);

        listaOpcionesMenu = new JPanel(new GridLayout(0, 1, 6, 6));
        listaOpcionesMenu.setOpaque(false);
        listaOpcionesMenu.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        cajon.add(listaOpcionesMenu, BorderLayout.CENTER);

        return cajon;
    }

    private void poblarOpcionesMenuPorRol() {
        listaOpcionesMenu.removeAll();
        botonesMenuActuales.clear();
        if (usuarioAutenticado == null) {
            return;
        }

        String rol = usuarioAutenticado.getRol().toUpperCase();
        boolean esPrivilegiado = "MASTER".equals(rol) || "ADMIN".equals(rol);
        boolean puedeOperar = esPrivilegiado || "OPERADOR".equals(rol);

        registrarOpcionMenu("Catálogo", true, MOD_CATALOGO);

        if (puedeOperar) {
            registrarOpcionMenu("Gestión Productos", false, MOD_GESTION_PRODUCTOS);
            registrarOpcionMenu("Movimientos Stock", false, MOD_MOVIMIENTOS_STOCK);
            registrarOpcionMenu("Kárdex", false, MOD_KARDEX);
        }

        if (esPrivilegiado) {
            registrarOpcionMenu("Importar CSV", false, MOD_IMPORTAR_CSV);
        }

        if ("MASTER".equals(rol)) {
            registrarOpcionMenu("Gestionar Usuarios", false, MOD_USUARIOS);
        }

        JButton btnCerrarSesion = crearBotonMenuTransparente("Cerrar Sesión", false);
        btnCerrarSesion.addActionListener(e -> {
            menuAbierto = false;
            progresoDeslizamiento = 0f;
            cajonMenuDeslizable.setVisible(false);
            cerrarSesionAEstadoLogin();
        });
        registrarBotonMenu(btnCerrarSesion);

        configurarNavegacionTecladoMenu(listaOpcionesMenu, botonesMenuActuales);
        listaOpcionesMenu.revalidate();
        listaOpcionesMenu.repaint();
    }

    private void registrarOpcionMenu(String etiqueta, boolean destacado, String claveModulo) {
        JButton btn = crearBotonMenuTransparente(etiqueta, destacado);
        btn.addActionListener(e -> {
            animarMenuLateral(false);
            abrirModuloExclusivo(claveModulo);
        });
        registrarBotonMenu(btn);
    }

    private void registrarBotonMenu(JButton boton) {
        botonesMenuActuales.add(boton);
        listaOpcionesMenu.add(boton);
    }

    private void enfocarPrimerBotonMenuSeguro() {
        if (!menuAbierto || botonesMenuActuales.isEmpty()) {
            return;
        }
        for (JButton b : botonesMenuActuales) {
            if (b != null && b.isEnabled() && b.isVisible()) {
                b.setFocusable(true);
                b.requestFocus();
                b.requestFocusInWindow();
                return;
            }
        }
    }

    private void enfocarAlCerrarMenu() {
        if (!ventanasMinimizadas.isEmpty() && barraMinimizadasLogin != null && barraMinimizadasLogin.isVisible()) {
            JButton primerChip = ventanasMinimizadas.values().iterator().next();
            primerChip.setFocusable(true);
            primerChip.requestFocus();
            primerChip.requestFocusInWindow();
        } else if (btnRayitasMenu != null) {
            btnRayitasMenu.setFocusable(true);
            btnRayitasMenu.requestFocus();
            btnRayitasMenu.requestFocusInWindow();
        }
    }

    private void configurarNavegacionTecladoMenu(JComponent contenedor, List<JButton> botones) {
        SeguridadUtil.habilitarNavegacionFlechas(contenedor);
        int total = botones.size();
        for (int i = 0; i < total; i++) {
            final int indiceActual = i;
            JButton btn = botones.get(i);
            btn.setFocusable(true);
            btn.setRequestFocusEnabled(true);

            InputMap im = btn.getInputMap(JComponent.WHEN_FOCUSED);
            ActionMap am = btn.getActionMap();

            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "menuSiguiente");
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "menuSiguiente");
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0), "menuSiguienteTab");
            am.put("menuSiguiente", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (!botones.isEmpty()) {
                        botones.get((indiceActual + 1) % botones.size()).requestFocusInWindow();
                    }
                }
            });
            am.put("menuSiguienteTab", am.get("menuSiguiente"));

            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "menuAnterior");
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "menuAnterior");
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.SHIFT_DOWN_MASK), "menuAnteriorTab");
            am.put("menuAnterior", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (!botones.isEmpty()) {
                        int prev = (indiceActual - 1 + botones.size()) % botones.size();
                        botones.get(prev).requestFocusInWindow();
                    }
                }
            });
            am.put("menuAnteriorTab", am.get("menuAnterior"));

            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "menuEjecutar");
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "menuEjecutar");
            am.put("menuEjecutar", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    btn.doClick();
                }
            });

            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "menuCerrar");
            am.put("menuCerrar", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    animarMenuLateral(false);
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
                    if (menuAbierto) {
                        Component opuesto = e.getOppositeComponent();
                        boolean sigueDentroDelMenu = opuesto != null && botones.contains(opuesto);
                        if (!sigueDentroDelMenu && !e.isTemporary()) {
                            SwingUtilities.invokeLater(() -> {
                                if (menuAbierto && !botones.contains(getFocusOwner())) {
                                    enfocarPrimerBotonMenuSeguro();
                                }
                            });
                        }
                    }
                }
            });
        }
    }

    private JButton crearBotonMenuTransparente(String texto, boolean destacado) {
        final boolean[] hover = {false};

        JButton btn = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                boolean oscuro = TemaEcosistemaUtil.isModoOscuro();
                boolean enfocado = isFocusOwner();

                if (hover[0] || enfocado) {
                    Color acento = TemaEcosistemaUtil.acentoPrimario();
                    g2.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), oscuro ? 165 : 145));
                    g2.fillRoundRect(0, 0, w, h, 10, 10);

                    if (enfocado) {
                        g2.setColor(new Color(255, 255, 255, 210));
                        g2.setStroke(new BasicStroke(1.4f));
                        g2.drawRoundRect(1, 1, w - 2, h - 2, 10, 10);
                    }
                } else if (destacado) {
                    g2.setColor(oscuro ? new Color(255, 255, 255, 22) : new Color(15, 23, 42, 16));
                    g2.fillRoundRect(0, 0, w, h, 10, 10);
                }

                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                Color txtColor = (hover[0] || enfocado)
                        ? Color.WHITE
                        : (oscuro ? new Color(241, 245, 249) : new Color(15, 23, 42));
                g2.setColor(txtColor);
                g2.drawString(getText(), 12, ((h - fm.getHeight()) / 2) + fm.getAscent());

                g2.dispose();
            }
        };

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover[0] = true;
                btn.requestFocusInWindow();
                btn.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover[0] = false;
                btn.repaint();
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

        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void animarMenuLateral(boolean abrir) {
        if (usuarioAutenticado == null) {
            return;
        }
        menuAbierto = abrir;

        if (abrir) {
            poblarOpcionesMenuPorRol();
            cajonMenuDeslizable.setVisible(true);
            cajonMenuDeslizable.revalidate();
            cajonMenuDeslizable.repaint();
            SwingUtilities.invokeLater(this::enfocarPrimerBotonMenuSeguro);
        } else {
            SwingUtilities.invokeLater(this::enfocarAlCerrarMenu);
        }

        if (timerDeslizamientoMenu != null && timerDeslizamientoMenu.isRunning()) {
            timerDeslizamientoMenu.stop();
        }

        timerDeslizamientoMenu = new Timer(15, e -> {
            if (menuAbierto) {
                progresoDeslizamiento = Math.min(1f, progresoDeslizamiento + 0.14f);
                if (!botonesMenuActuales.contains(getFocusOwner())) {
                    enfocarPrimerBotonMenuSeguro();
                }
            } else {
                progresoDeslizamiento = Math.max(0f, progresoDeslizamiento - 0.16f);
            }

            posicionarCajonMenu(capaMarca3D.getWidth(), capaMarca3D.getHeight());
            cajonMenuDeslizable.repaint();
            lienzoLogo3D.repaint();

            if (menuAbierto && progresoDeslizamiento >= 1f) {
                enfocarPrimerBotonMenuSeguro();
                ((Timer) e.getSource()).stop();
            } else if (!menuAbierto && progresoDeslizamiento <= 0f) {
                cajonMenuDeslizable.setVisible(false);
                enfocarAlCerrarMenu();
                ((Timer) e.getSource()).stop();
            }
        });
        timerDeslizamientoMenu.start();
    }

    private void posicionarCajonMenu(int anchoCapa, int altoCapa) {
        if (cajonMenuDeslizable == null || anchoCapa <= 0 || altoCapa <= 0) {
            return;
        }
        int anchoCajon = Math.min(232, anchoCapa - 24);
        int altoCajon = Math.max(120, altoCapa - 60);
        int xOculto = -anchoCajon - 8;
        int xVisible = 12;
        int xActual = Math.round(xOculto + (xVisible - xOculto) * progresoDeslizamiento);
        cajonMenuDeslizable.setBounds(xActual, 46, anchoCajon, altoCajon);
    }

    private void abrirModuloExclusivo(String claveModulo) {
        if (usuarioAutenticado == null) {
            return;
        }
        SesionUsuario.iniciarSesion(usuarioAutenticado.getUsername().toUpperCase(), usuarioAutenticado.getRol());

        boolean esPrivilegiado = "MASTER".equalsIgnoreCase(usuarioAutenticado.getRol())
                || "ADMIN".equalsIgnoreCase(usuarioAutenticado.getRol());
        JFrame ownerFrame = obtenerOwnerJFrame();

        switch (claveModulo) {
            case MOD_CATALOGO -> {
                FrmPrincipal vistaCatalogo = new FrmPrincipal(usuarioAutenticado, MOD_CATALOGO);
                registrarVentanaAbierta(vistaCatalogo, vistaCatalogo.getTitle(), null);
                vistaCatalogo.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosed(WindowEvent e) {
                        notificarVentanaCerrada(vistaCatalogo);
                    }
                });
                vistaCatalogo.setVisible(true);
            }
            case MOD_GESTION_PRODUCTOS -> {
                InventarioService srvGestion = new InventarioService();
                srvGestion.sincronizarSaldoInicialSiVacio();
                DlgGestionProductos dlgGestion = new DlgGestionProductos(ownerFrame, srvGestion, esPrivilegiado, null);
                configurarDialogoDesdeLogin(dlgGestion);
            }
            case MOD_MOVIMIENTOS_STOCK -> {
                InventarioService srvMov = new InventarioService();
                srvMov.sincronizarSaldoInicialSiVacio();
                DlgMovimientosStock dlgMov = new DlgMovimientosStock(ownerFrame, srvMov, null);
                configurarDialogoDesdeLogin(dlgMov);
            }
            case MOD_KARDEX -> {
                InventarioService srvKardex = new InventarioService();
                srvKardex.sincronizarSaldoInicialSiVacio();
                DlgReportes dlgKardex = new DlgReportes(ownerFrame, srvKardex, esPrivilegiado);
                configurarDialogoDesdeLogin(dlgKardex);
            }
            case MOD_IMPORTAR_CSV -> ejecutarImportacionCsvExclusiva(esPrivilegiado);
            case MOD_USUARIOS -> {
                DlgGestionUsuarios dlgUsers = new DlgGestionUsuarios(ownerFrame);
                configurarDialogoDesdeLogin(dlgUsers);
            }
            default -> {
            }
        }
    }

    private void configurarDialogoDesdeLogin(JDialog dialogo) {
        dialogo.setModal(false);
        dialogo.setLocationRelativeTo(this);
        registrarVentanaAbierta(dialogo, dialogo.getTitle(), null);
        dialogo.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                notificarVentanaCerrada(dialogo);
            }
        });
        dialogo.setVisible(true);
    }

    private void ejecutarImportacionCsvExclusiva(boolean esPrivilegiado) {
        if (!esPrivilegiado) {
            JOptionPane.showMessageDialog(
                    this,
                    "Acceso denegado: Solo usuarios MASTER o ADMIN pueden importar inventarios.",
                    "Seguridad",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        InventarioService servicio = new InventarioService();
        servicio.sincronizarSaldoInicialSiVacio();

        final int[] eleccion = {2};
        JDialog dlg = new JDialog(this, "Importar Inventario CSV", true);
        dlg.setUndecorated(true);
        SeguridadUtil.aplicarIcono(dlg);
        dlg.setSize(520, 275);
        dlg.setMinimumSize(new Dimension(480, 260));
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(10, 10));
        SeguridadUtil.vincularCierreConEsc(dlg, dlg.getRootPane());

        JPanel raiz = new JPanel(new BorderLayout(10, 10));
        raiz.setBackground(TemaEcosistemaUtil.fondoPrincipal());
        raiz.setBorder(BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1));
        dlg.setContentPane(raiz);

        JLabel lblMsg = new JLabel(
                "<html><body style='font-family: Segoe UI, sans-serif; font-size: 12px;'>"
                        + "<b>Importación / Exportación de Plantilla CSV</b><br><br>"
                        + "Columnas: <code>Codigo ; Nombre ; Descripcion ; Categoria ; Precio ; Existencias ; [StockMinimo]</code><br><br>"
                        + "<span style='font-size:11px;'>Atajos: <b>Alt+S</b> Seleccionar CSV • <b>Alt+P</b> Descargar Plantilla • <b>Alt+A</b> o <b>Esc</b> Cancelar</span>"
                        + "</body></html>"
        );
        lblMsg.setForeground(TemaEcosistemaUtil.textoPrincipal());
        lblMsg.setBorder(BorderFactory.createEmptyBorder(14, 18, 6, 18));
        raiz.add(lblMsg, BorderLayout.CENTER);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        panelBotones.setOpaque(false);
        panelBotones.setBorder(BorderFactory.createEmptyBorder(0, 14, 6, 14));

        JButton btnSel = SeguridadUtil.crearBoton3D("Seleccionar CSV", true, 14);
        btnSel.setPreferredSize(new Dimension(145, 38));
        btnSel.setMnemonic(KeyEvent.VK_S);
        btnSel.setDisplayedMnemonicIndex(0);
        btnSel.setToolTipText("Presione ALT + S o ENTER para seleccionar archivo CSV");
        btnSel.addActionListener(e -> {
            eleccion[0] = 0;
            dlg.dispose();
        });

        JButton btnPlantilla = SeguridadUtil.crearBoton3D("Descargar Plantilla", false, 14);
        btnPlantilla.setPreferredSize(new Dimension(155, 38));
        btnPlantilla.setMnemonic(KeyEvent.VK_P);
        btnPlantilla.setDisplayedMnemonicIndex(10);
        btnPlantilla.setToolTipText("Presione ALT + P para descargar la plantilla CSV");
        btnPlantilla.addActionListener(e -> {
            eleccion[0] = 1;
            dlg.dispose();
        });

        JButton btnCancel = SeguridadUtil.crearBoton3D("Cancelar", false, 14);
        btnCancel.setPreferredSize(new Dimension(105, 38));
        btnCancel.setMnemonic(KeyEvent.VK_A);
        btnCancel.setDisplayedMnemonicIndex(1);
        btnCancel.setToolTipText("Presione ALT + A o ESC para cancelar");
        btnCancel.addActionListener(e -> {
            eleccion[0] = 2;
            dlg.dispose();
        });

        panelBotones.add(btnSel);
        panelBotones.add(btnPlantilla);
        panelBotones.add(btnCancel);
        SeguridadUtil.habilitarNavegacionFlechas(panelBotones);
        raiz.add(panelBotones, BorderLayout.SOUTH);

        TemaEcosistemaUtil.vincularVentana(dlg, () -> {
            TemaEcosistemaUtil.aplicarTemaVentana(dlg);
            raiz.setBackground(TemaEcosistemaUtil.fondoPrincipal());
            lblMsg.setForeground(TemaEcosistemaUtil.textoPrincipal());
            btnSel.repaint();
            btnPlantilla.repaint();
            btnCancel.repaint();
        });
        SeguridadUtil.aplicarBarraTitulo3D(dlg, dlg.getTitle(), dlg::dispose);

        dlg.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                SwingUtilities.invokeLater(btnSel::requestFocusInWindow);
            }
        });

        dlg.setVisible(true);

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
                    InventarioService.ResultadoImportacion res = servicio.importarDesdeCSV(archivoOrigen);
                    JOptionPane.showMessageDialog(
                            this,
                            "Importados: " + res.getImportados() + "\nOmitidos: " + res.getOmitidos(),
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

    private void alIniciarSesionExitoso(Usuario user) {
        this.usuarioAutenticado = user;
        String titulo = "Inventario — " + user.getRol().toUpperCase();
        setTitle(titulo);
        if (lblTituloBarra != null) {
            lblTituloBarra.setText(titulo);
        }
        menuAbierto = false;
        progresoDeslizamiento = 0f;
        if (cajonMenuDeslizable != null) {
            cajonMenuDeslizable.setVisible(false);
            posicionarCajonMenu(capaMarca3D.getWidth(), capaMarca3D.getHeight());
        }
        layoutRecuadro.show(recuadroCentral, CARTA_MARCA_3D);
        ajustarAlturaVentanaMaster();
        capaMarca3D.repaint();
        SwingUtilities.invokeLater(() -> {
            if (btnRayitasMenu != null) {
                btnRayitasMenu.requestFocusInWindow();
            }
        });
    }

    private void cerrarSesionAEstadoLogin() {
        if (tieneVentanasAbiertasOMinimizadas()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Cierre primero las ventanas abiertas o minimizadas antes de cerrar sesión.",
                    "Ventanas Activas",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        if (timerDeslizamientoMenu != null && timerDeslizamientoMenu.isRunning()) {
            timerDeslizamientoMenu.stop();
        }
        menuAbierto = false;
        progresoDeslizamiento = 0f;
        if (cajonMenuDeslizable != null) {
            cajonMenuDeslizable.setVisible(false);
        }
        ventanasHijasActivas.clear();
        ventanasMinimizadas.clear();
        titulosVentanasMinimizadas.clear();
        callbacksRestaurar.clear();
        if (barraMinimizadasLogin != null) {
            barraMinimizadasLogin.removeAll();
        }
        refrescarBarraChips();

        this.usuarioAutenticado = null;
        String titulo = "Sistema de Gestión de Inventario";
        setTitle(titulo);
        if (lblTituloBarra != null) {
            lblTituloBarra.setText(titulo);
        }
        txtUsuario.setText("");
        txtPassword.setText("");
        setSize(ANCHO_VENTANA, ALTO_VENTANA);
        actualizarFormaVentana();
        layoutRecuadro.show(recuadroCentral, CARTA_CREDENCIALES);
        txtUsuario.requestFocusInWindow();
    }

    private void actualizarFormaVentana() {
        try {
            if (maximizado) {
                setShape(null);
            } else {
                setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 18, 18));
            }
        } catch (UnsupportedOperationException ignored) {
        }
    }

    private void alternarMaximizado() {
        if (!maximizado) {
            boundsNormales = getBounds();
            setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
            maximizado = true;
            actualizarFormaVentana();
            revalidate();
            repaint();
        } else {
            if (boundsNormales != null) {
                setBounds(boundsNormales);
            } else {
                int filas = !ventanasMinimizadas.isEmpty() ? (int) Math.ceil(ventanasMinimizadas.size() / 3.0) : 0;
                int extra = filas > 0 ? filas * 28 + 4 : 0;
                setSize(ANCHO_VENTANA, ALTO_VENTANA + extra);
                setLocationRelativeTo(null);
            }
            maximizado = false;
            actualizarFormaVentana();
            ajustarAlturaVentanaMaster();
            revalidate();
            repaint();
        }
    }

    private JPanel crearBarraSuperior() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setPreferredSize(new Dimension(0, ALTO_BARRA));

        JPanel izq = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 9));
        izq.setOpaque(false);

        Image iconoBase = SeguridadUtil.obtenerIconoAplicacion();
        if (iconoBase != null) {
            izq.add(new JLabel(new ImageIcon(iconoBase.getScaledInstance(16, 16, Image.SCALE_SMOOTH))));
        }

        lblTituloBarra = new JLabel("Sistema de Gestión de Inventario");
        lblTituloBarra.setFont(new Font("Segoe UI", Font.BOLD, 11));
        izq.add(lblTituloBarra);
        barra.add(izq, BorderLayout.WEST);

        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 4));
        der.setOpaque(false);

        final float[] elevTema = {0f};
        final boolean[] hoverTema = {false};
        btnCambiarTema = new JButton("Tema") {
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
                        ? mezclarColor(new Color(38, 49, 66), new Color(56, 72, 96), factor)
                        : mezclarColor(new Color(226, 232, 240), new Color(248, 250, 252), factor);
                Color cBot = oscuro ? new Color(18, 25, 36) : new Color(203, 213, 225);

                int offY = presionado ? 2 : Math.round(1f * (1f - factor));
                int altoCuerpo = h - 3;

                if (!presionado) {
                    g2.setColor(new Color(0, 0, 0, 45 + Math.round(35f * factor)));
                    g2.fillRoundRect(1, offY + 2, w - 2, altoCuerpo, 18, 18);
                }

                g2.setPaint(new GradientPaint(0, offY, cTop, 0, offY + altoCuerpo, cBot));
                g2.fillRoundRect(1, offY, w - 2, altoCuerpo, 18, 18);

                g2.setColor(new Color(255, 255, 255, enfocado ? 200 : (oscuro ? 50 : 140)));
                g2.drawRoundRect(1, offY, w - 3, altoCuerpo - 1, 18, 18);

                String etiqueta = oscuro ? "Claro" : "Oscuro";
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int tamIcono = 11;
                int espacio = 4;
                int anchoTotal = tamIcono + espacio + fm.stringWidth(etiqueta);

                int startX = (w - anchoTotal) / 2;
                int centerY = offY + (altoCuerpo / 2);
                int ix = startX + (tamIcono / 2);
                int iy = centerY;

                if (oscuro) {
                    g2.setColor(new Color(251, 191, 36));
                    g2.fillOval(ix - 3, iy - 3, 6, 6);
                    g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    for (int i = 0; i < 8; i++) {
                        double ang = i * Math.PI / 4.0;
                        int x1 = ix + (int) Math.round(Math.cos(ang) * 4.2);
                        int y1 = iy + (int) Math.round(Math.sin(ang) * 4.2);
                        int x2 = ix + (int) Math.round(Math.cos(ang) * 5.8);
                        int y2 = iy + (int) Math.round(Math.sin(ang) * 5.8);
                        g2.drawLine(x1, y1, x2, y2);
                    }
                } else {
                    g2.setColor(new Color(37, 99, 235));
                    g2.fillOval(ix - 4, iy - 4, 8, 8);
                    g2.setColor(mezclarColor(cTop, cBot, 0.5f));
                    g2.fillOval(ix - 1, iy - 5, 7, 7);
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

        btnCambiarTema.setPreferredSize(new Dimension(74, 28));
        btnCambiarTema.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btnCambiarTema.setMargin(new Insets(0, 0, 0, 0));
        btnCambiarTema.setFocusPainted(false);
        btnCambiarTema.setBorderPainted(false);
        btnCambiarTema.setContentAreaFilled(false);
        btnCambiarTema.setOpaque(false);
        btnCambiarTema.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCambiarTema.setToolTipText("Cambiar colores de todo el ecosistema (Ctrl+T)");
        btnCambiarTema.addActionListener(e -> TemaEcosistemaUtil.alternarTema());
        der.add(btnCambiarTema);

        JButton btnMin = crearBotonVentana3D("MIN", "Minimizar");
        btnMin.addActionListener(e -> minimizarVentanaLogin());

        JButton btnMax = crearBotonVentana3D("MAX", "Maximizar / Restaurar");
        btnMax.addActionListener(e -> alternarMaximizado());

        JButton btnCerrar = crearBotonVentana3D("CLOSE", "Salir");
        btnCerrar.addActionListener(e -> confirmarSalidaSistema());

        der.add(btnMin);
        der.add(btnMax);
        der.add(btnCerrar);
        barra.add(der, BorderLayout.EAST);

        final Point[] puntoArrastre = {null};
        barra.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                puntoArrastre[0] = e.getPoint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    alternarMaximizado();
                }
            }
        });
        barra.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (puntoArrastre[0] != null && !maximizado) {
                    Point loc = getLocation();
                    setLocation(loc.x + e.getX() - puntoArrastre[0].x, loc.y + e.getY() - puntoArrastre[0].y);
                }
            }
        });

        return barra;
    }

    private JButton crearBotonVentana3D(String tipo, String tooltip) {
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

                Color cuerpo = mezclarColor(colorBase, colorHover, factor);
                int offsetY = presionado ? 2 : Math.round(1f * (1f - factor));
                int diametro = Math.min(w, h) - 4;
                int xPill = (w - diametro) / 2;
                int yPill = ((h - diametro) / 2) + offsetY - 1;

                if (!presionado) {
                    g2.setColor(new Color(0, 0, 0, (oscuro ? 80 : 95) + Math.round(40f * factor)));
                    g2.fillOval(xPill, yPill + 2, diametro, diametro);
                }

                g2.setPaint(new GradientPaint(
                        xPill, yPill, aclararColor(cuerpo, 28 + Math.round(12f * factor)),
                        xPill, yPill + diametro, oscurecerColor(cuerpo, 28)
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
                } else if ("CLOSE".equals(tipo)) {
                    g2.drawLine(cx - 4, cy - 4, cx + 4, cy + 4);
                    g2.drawLine(cx + 4, cy - 4, cx - 4, cy + 4);
                }

                g2.dispose();
            }
        };

        btn.setPreferredSize(new Dimension(26, 26));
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

    private void aplicarTemaActual() {
        boolean oscuro = TemaEcosistemaUtil.isModoOscuro();

        panelRaiz.setBackground(TemaEcosistemaUtil.fondoPrincipal());
        panelRaiz.setBorder(BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1));

        barraSuperior.setBackground(TemaEcosistemaUtil.fondoBarraTitulo());
        lblTituloBarra.setForeground(TemaEcosistemaUtil.textoBarraTitulo());
        barraSuperior.repaint();

        btnCambiarTema.setText(oscuro ? "Claro" : "Oscuro");
        btnCambiarTema.repaint();

        contenedorSur.setBackground(TemaEcosistemaUtil.fondoPrincipal());
        panelPie.setBackground(TemaEcosistemaUtil.fondoPrincipal());

        if (barraMinimizadasLogin != null) {
            for (JButton chip : ventanasMinimizadas.values()) {
                chip.repaint();
            }
            barraMinimizadasLogin.repaint();
        }

        if (btnRayitasMenu != null) {
            btnRayitasMenu.repaint();
        }
        if (cajonMenuDeslizable != null) {
            cajonMenuDeslizable.repaint();
        }
        if (listaOpcionesMenu != null) {
            listaOpcionesMenu.repaint();
        }
        if (recuadroCentral != null) {
            recuadroCentral.repaint();
        }

        lblEncabezadoAcceso.setForeground(TemaEcosistemaUtil.textoPrincipal());
        lblEtiquetaUsuario.setForeground(TemaEcosistemaUtil.textoPrincipal());
        lblEtiquetaPassword.setForeground(TemaEcosistemaUtil.textoPrincipal());
        lblVersion.setForeground(TemaEcosistemaUtil.textoSecundario());

        estilizarCampo(txtUsuario);
        estilizarCampo(txtPassword);

        repaint();
    }

    private void estilizarCampo(JTextField campo) {
        campo.setBackground(TemaEcosistemaUtil.fondoInput());
        campo.setForeground(TemaEcosistemaUtil.textoPrincipal());
        campo.setCaretColor(TemaEcosistemaUtil.textoPrincipal());
        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaEcosistemaUtil.bordeSutil(), 1, true),
                BorderFactory.createEmptyBorder(4, 12, 4, 12)
        ));
    }

    private void confirmarSalidaSistema() {
        if (tieneVentanasAbiertasOMinimizadas()) {
            JOptionPane.showMessageDialog(
                    this,
                    "No puede cerrar la ventana principal mientras existan ventanas abiertas o minimizadas.",
                    "Ventanas Abiertas",
                    JOptionPane.WARNING_MESSAGE
            );
            abrirSelectorVentanasEmergente();
            return;
        }

        Icon iconoRojo = new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2.setColor(new Color(220, 38, 38));
                g2.fillOval(x + 2, y + 2, 32, 32);

                g2.setColor(Color.WHITE);
                g2.fillRoundRect(x + 16, y + 9, 4, 12, 2, 2);
                g2.fillOval(x + 16, y + 23, 4, 4);

                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 36;
            }

            @Override
            public int getIconHeight() {
                return 36;
            }
        };

        int opcion = JOptionPane.showConfirmDialog(
                this,
                "¿Está seguro que desea salir del Sistema de Inventario?",
                "Confirmar Salida",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                iconoRojo
        );
        if (opcion == JOptionPane.YES_OPTION) {
            System.exit(0);
        }
    }

    private void abrirVentanaRegistroDirecto() {
        DlgRegistroConsulta dlg = new DlgRegistroConsulta(obtenerOwnerJFrame(), "");
        dlg.setVisible(true);
        if (dlg.getUsuarioCreado() != null) {
            txtUsuario.setText(dlg.getUsuarioCreado().toUpperCase());
            txtPassword.setText("");
            txtPassword.requestFocusInWindow();
        }
    }

    private void intentarLogin() {
        String usuario = txtUsuario.getText().trim().toLowerCase();
        char[] passwordChars = txtPassword.getPassword();

        if (usuario.isEmpty() || passwordChars.length == 0) {
            JOptionPane.showMessageDialog(this, "Por favor llene todos los campos", "Aviso", JOptionPane.WARNING_MESSAGE);
            if (usuario.isEmpty()) {
                txtUsuario.requestFocusInWindow();
            } else {
                txtPassword.requestFocusInWindow();
            }
            return;
        }

        String passwordPlana = new String(passwordChars);
        Arrays.fill(passwordChars, '0');
        String passwordHasheada = SeguridadUtil.hashearPassword(passwordPlana);

        try {
            UsuarioDAO dao = new UsuarioDAO();
            Usuario userLogueado = dao.validarLogin(usuario, passwordHasheada);

            if (userLogueado != null) {
                SesionUsuario.iniciarSesion(userLogueado.getUsername().toUpperCase(), userLogueado.getRol());
                txtUsuario.setText("");
                txtPassword.setText("");
                alIniciarSesionExitoso(userLogueado);
            } else if (dao.existeUsuario(usuario)) {
                JOptionPane.showMessageDialog(this, "Contraseña incorrecta.", "Error", JOptionPane.ERROR_MESSAGE);
                txtPassword.setText("");
                txtPassword.requestFocusInWindow();
            } else {
                JOptionPane.showMessageDialog(
                        this,
                        "El usuario '" + usuario.toUpperCase() + "' no está registrado. Se abrirá el registro.",
                        "Usuario no encontrado",
                        JOptionPane.INFORMATION_MESSAGE
                );
                DlgRegistroConsulta dlg = new DlgRegistroConsulta(obtenerOwnerJFrame(), usuario);
                dlg.setVisible(true);

                if (dlg.getUsuarioCreado() != null) {
                    txtUsuario.setText(dlg.getUsuarioCreado().toUpperCase());
                    txtPassword.setText("");
                    txtPassword.requestFocusInWindow();
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error de conexión a MongoDB.\n" + ex.getMessage(), "Error de BD", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void dispose() {
        if (timerAnimacionLogo != null) {
            timerAnimacionLogo.stop();
        }
        if (timerDeslizamientoMenu != null) {
            timerDeslizamientoMenu.stop();
        }
        TemaEcosistemaUtil.removerOyente(listenerTema);
        super.dispose();
    }
}