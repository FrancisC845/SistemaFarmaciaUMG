package clientes;
import modelos.Usuario;
import protocolo.MensajeSocket;
import java.io.*;
import java.net.Socket;
import java.util.concurrent.locks.ReentrantLock;
import javax.swing.*;
import java.awt.*;
public class InterfazVentas extends JFrame {
    private Socket             socket;
    private ObjectOutputStream salida;
    private ObjectInputStream  entrada;
    private volatile boolean   conectado      = false;
    private Usuario            pacienteActual = null;
    private final ReentrantLock atencionLock  = new ReentrantLock();
    private volatile boolean   atendiendoAhora = false;
    private Timer  timerCrono;
    private int    segundos      = 0;
    private int    ventasTurno   = 0;
    private double ingresosTurno = 0;
    private JTextField    txtIp, txtProducto, txtMonto;
    private JComboBox<String> cbMetodo, cbCategoria;
    private JButton       btnConectar, btnAtender, btnCerrarVenta;
    private JLabel        lblEstado, lblCronometro;
    private JLabel        lblTicket, lblNombre, lblDpi, lblServicio;
    private JLabel        lblGeneral, lblPrioritaria, lblVentas;
    private JTextArea     areaLog;
    private static final Color HDR_BG     = new Color(10, 40, 100);
    private static final Color HDR_ACENTO = new Color(96, 165, 250);  
    private static final Color HDR_TEXTO  = Color.WHITE;
    private static final Color HDR_SUBTXT = new Color(191, 219, 254); 
    private static final Color BODY_BG    = new Color(15,  23,  42);
    private static final Color PANEL_BG   = new Color(22,  34,  62);
    private static final Color CARD_BG    = new Color(30,  46,  80);
    private static final Color BORDE      = new Color(51,  75, 120);
    private static final Color TXT_PRIMO  = Color.WHITE;
    private static final Color TXT_SEC    = new Color(186, 214, 255);
    private static final Color VERDE_BTN  = new Color(22, 163,  74);
    private static final Color AZUL_BTN   = new Color(37,  99, 235);
    private static final Color ROJO_BTN   = new Color(220,  38,  38);
    private static final Color AMBAR      = new Color(251, 191,  36);
    private static final Color AMBAR_BG   = new Color( 40,  30,   5);
    private static final String[] CATEGORIAS = {
        "Medicamento sin receta", "Vitaminas / suplementos",
        "Productos de higiene personal", "Material médico / apósitos",
        "Cosméticos farmacéuticos", "Otros productos"
    };
    private static final String[] METODOS_PAGO = {
        "Efectivo", "Tarjeta crédito", "Tarjeta débito",
        "Transferencia bancaria", "Vale / cupón descuento"
    };
    public InterfazVentas() {
        super("PC5 — Caja / Ventas Directas | Farmacia UMG");
        construirUI();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }
    private void construirUI() {
        getContentPane().setBackground(BODY_BG);
        setLayout(new BorderLayout(0, 0));
        add(crearEncabezado(), BorderLayout.NORTH);
        add(crearCuerpo(),     BorderLayout.CENTER);
        add(crearLog(),        BorderLayout.SOUTH);
    }
    private JPanel crearEncabezado() {
        JPanel p = new JPanel(new BorderLayout(20, 0));
        p.setBackground(HDR_BG);
        p.setBorder(BorderFactory.createEmptyBorder(14, 26, 14, 26));
        JPanel izq = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        izq.setOpaque(false);
        JLabel icono = new JLabel("💊");
        icono.setFont(new Font("Serif", Font.BOLD, 34));
        JPanel t = new JPanel(new GridLayout(2, 1, 0, 3));
        t.setOpaque(false);
        JLabel n = new JLabel("FARMACIA UMG");
        n.setFont(new Font("Monospaced", Font.BOLD, 20));
        n.setForeground(HDR_TEXTO);
        JLabel s = new JLabel("PC5 — Caja / Ventas Directas sin Receta");
        s.setFont(new Font("Monospaced", Font.PLAIN, 12));
        s.setForeground(HDR_SUBTXT);
        t.add(n); t.add(s);
        izq.add(icono); izq.add(t);
        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
        der.setOpaque(false);
        JLabel lIp = new JLabel("IP Servidor:");
        lIp.setFont(new Font("Monospaced", Font.BOLD, 12));
        lIp.setForeground(HDR_SUBTXT);
        txtIp = new JTextField("127.0.0.1", 13); estilizarCampoOscuro(txtIp);
        btnConectar = boton("Conectar", VERDE_BTN, Color.WHITE);
        lblEstado   = badge("● Desconectado", new Color(252, 165, 165), new Color(80, 20, 20));
        lblGeneral     = badge("General: -",    TXT_SEC,  PANEL_BG);
        lblPrioritaria = badge("Prior: -",      AMBAR,    AMBAR_BG);
        lblVentas      = badge("Ventas: 0 | Q0.00", new Color(253, 224, 71), HDR_BG);
        btnConectar.addActionListener(e -> toggleConexion());
        for (JComponent c : new JComponent[]{lIp, txtIp, btnConectar, lblEstado,
                lblGeneral, lblPrioritaria, lblVentas})
            der.add(c);
        p.add(izq, BorderLayout.WEST);
        p.add(der, BorderLayout.EAST);
        return p;
    }
    private JPanel crearCuerpo() {
        JPanel p = new JPanel(new BorderLayout(20, 0));
        p.setBackground(BODY_BG);
        p.setBorder(BorderFactory.createEmptyBorder(18, 22, 10, 22));
        JPanel izq = new JPanel(new BorderLayout(0, 14));
        izq.setOpaque(false);
        izq.setPreferredSize(new Dimension(280, 0));
        JPanel panelCrono = new JPanel(new BorderLayout(0, 6));
        panelCrono.setBackground(CARD_BG);
        panelCrono.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE),
                BorderFactory.createEmptyBorder(24, 20, 24, 20)));
        lblCronometro = new JLabel("00:00", JLabel.CENTER);
        lblCronometro.setFont(new Font("Monospaced", Font.BOLD, 72));
        lblCronometro.setForeground(HDR_ACENTO);          
        JLabel lCronoT = new JLabel("Tiempo en caja", JLabel.CENTER);
        lCronoT.setFont(new Font("Monospaced", Font.PLAIN, 13));
        lCronoT.setForeground(TXT_SEC);
        panelCrono.add(lblCronometro, BorderLayout.CENTER);
        panelCrono.add(lCronoT,       BorderLayout.SOUTH);
        JPanel bots = new JPanel(new GridLayout(2, 1, 0, 10));
        bots.setOpaque(false);
        btnAtender    = boton("▶  LLAMAR DE VENTANILLA", VERDE_BTN, Color.WHITE);
        btnCerrarVenta = boton("💰  COBRAR Y CERRAR",  AZUL_BTN,  Color.WHITE);
        btnAtender.setFont(new Font("Monospaced", Font.BOLD, 15));
        btnCerrarVenta.setFont(new Font("Monospaced", Font.BOLD, 15));
        btnCerrarVenta.setEnabled(false);
        btnAtender.setEnabled(false);
        bots.add(btnAtender); bots.add(btnCerrarVenta);
        btnAtender.addActionListener(e -> solicitarSiguiente());
        btnCerrarVenta.addActionListener(e -> cerrarVenta());
        izq.add(panelCrono, BorderLayout.NORTH);
        izq.add(bots,       BorderLayout.CENTER);
        JPanel der = new JPanel(new BorderLayout(0, 14));
        der.setOpaque(false);
        JPanel ficha = new JPanel(new GridLayout(4, 2, 12, 10));
        ficha.setBackground(CARD_BG);
        ficha.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, HDR_ACENTO),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)));
        lblTicket  = dato("—"); lblNombre  = dato("—");
        lblDpi     = dato("—"); lblServicio = dato("—");
        ficha.add(eti("Turno:")); ficha.add(lblTicket);
        ficha.add(eti("DPI:"));   ficha.add(lblDpi);
        ficha.add(eti("Cliente:")); ficha.add(lblNombre);
        ficha.add(eti("Servicio:")); ficha.add(lblServicio);
        JPanel fv = new JPanel(new GridBagLayout());
        fv.setBackground(CARD_BG);
        fv.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(7, 5, 7, 5);
        g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        JLabel titFv = new JLabel("Detalle de Venta");
        titFv.setFont(new Font("Monospaced", Font.BOLD, 14));
        titFv.setForeground(HDR_ACENTO);                  
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2; fv.add(titFv, g);
        cbCategoria = new JComboBox<>(CATEGORIAS); estilizarCombo(cbCategoria);
        txtProducto = new JTextField(); estilizarCampo(txtProducto);
        txtMonto    = new JTextField(); estilizarCampo(txtMonto);
        cbMetodo    = new JComboBox<>(METODOS_PAGO); estilizarCombo(cbMetodo);
        g.gridwidth = 1; g.weightx = 0;
        filaForm(fv, g, 1, "Categoría:",        cbCategoria);
        filaForm(fv, g, 2, "Producto / descripción:", txtProducto);
        filaForm(fv, g, 3, "Monto (Q):",         txtMonto);
        filaForm(fv, g, 4, "Método de pago:",    cbMetodo);
        der.add(ficha, BorderLayout.NORTH);
        der.add(fv,    BorderLayout.CENTER);
        p.add(izq, BorderLayout.WEST);
        p.add(der, BorderLayout.CENTER);
        return p;
    }
    private JPanel crearLog() {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setBackground(BODY_BG);
        p.setBorder(BorderFactory.createEmptyBorder(4, 22, 14, 22));
        p.setPreferredSize(new Dimension(0, 140));
        JLabel l = new JLabel("Registro de ventas del turno — PC5 Caja");
        l.setFont(new Font("Monospaced", Font.BOLD, 12));
        l.setForeground(TXT_SEC);
        areaLog = new JTextArea();
        areaLog.setEditable(false);
        areaLog.setBackground(new Color(8, 15, 30));
        areaLog.setForeground(new Color(147, 197, 253));  
        areaLog.setFont(new Font("Monospaced", Font.PLAIN, 12));
        areaLog.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JScrollPane sc = new JScrollPane(areaLog);
        sc.setBorder(BorderFactory.createLineBorder(BORDE));
        p.add(l, BorderLayout.NORTH);
        p.add(sc, BorderLayout.CENTER);
        return p;
    }
    private void toggleConexion() {
        if (!conectado) {
            new Thread(() -> {
                try {
                    socket = new Socket(txtIp.getText().trim(), 9090);
                    salida = new ObjectOutputStream(socket.getOutputStream());
                    salida.flush();
                    entrada = new ObjectInputStream(socket.getInputStream());
                    conectado = true;
                    SwingUtilities.invokeLater(() -> {
                        lblEstado.setText("● Conectado");
                        lblEstado.setForeground(new Color(134, 239, 172));
                        lblEstado.setBackground(new Color(5, 46, 22));
                        btnConectar.setText("Desconectar");
                        btnAtender.setEnabled(true);
                        log("Conectado como PC5-CAJA");
                    });
                } catch (IOException e) {
                    SwingUtilities.invokeLater(() -> log("Error: " + e.getMessage()));
                }
            }, "CxPC5").start();
        } else {
            conectado = false;
            try { if (socket != null) socket.close(); } catch (IOException ignored) {}
            lblEstado.setText("● Desconectado");
            lblEstado.setForeground(new Color(252, 165, 165));
            lblEstado.setBackground(new Color(80, 20, 20));
            btnConectar.setText("Conectar");
            btnAtender.setEnabled(false);
        }
    }
    private void solicitarSiguiente() {
        if (!atencionLock.tryLock()) { log("Cierre la venta actual primero."); return; }
        new Thread(() -> {
            try {
                enviar(MensajeSocket.solicitarSiguienteCaja());
                MensajeSocket resp = (MensajeSocket) entrada.readObject();
                SwingUtilities.invokeLater(() -> {
                    if (resp.getTipo() == MensajeSocket.TipoMensaje.USUARIO_ASIGNADO) {
                        pacienteActual  = resp.getUsuario();
                        atendiendoAhora = true;
                        mostrarPaciente(pacienteActual);
                        iniciarCrono();
                        actualizarColas(resp);
                        btnAtender.setEnabled(false);
                        btnCerrarVenta.setEnabled(true);
                        log("Cliente en caja: " + pacienteActual.getNombre()
                                + " | Turno #" + pacienteActual.getTicket());
                    } else {
                        atencionLock.unlock();
                        log("No hay pacientes esperando en caja. Deben ser atendidos primero en ventanilla (PC3 o PC4).");
                    }
                });
            } catch (IOException | ClassNotFoundException e) {
                atencionLock.unlock();
                SwingUtilities.invokeLater(() -> log("Error: " + e.getMessage()));
            }
        }, "SolPC5").start();
    }
    private void cerrarVenta() {
        if (pacienteActual == null) return;
        String producto = txtProducto.getText().trim();
        String montoStr = txtMonto.getText().trim();
        if (producto.isEmpty() || montoStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese producto y monto.",
                    "Campos requeridos", JOptionPane.WARNING_MESSAGE); return;
        }
        double monto;
        try { monto = Double.parseDouble(montoStr); }
        catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Monto inválido.", "Error",
                    JOptionPane.ERROR_MESSAGE); return;
        }
        detenerCrono();
        pacienteActual.setVentanilla("PC5");
        String categ  = (String) cbCategoria.getSelectedItem();
        String metodo = (String) cbMetodo.getSelectedItem();
        pacienteActual.setMotivo("VENTA: [" + categ + "] " + producto
                + " | Q" + String.format("%.2f", monto) + " | " + metodo);
        final double mf = monto;
        new Thread(() -> {
            try {
                enviar(MensajeSocket.finalizarAtencion(pacienteActual,
                        MensajeSocket.Origen.PC5_VENTAS));
                MensajeSocket ack = (MensajeSocket) entrada.readObject();
                SwingUtilities.invokeLater(() -> {
                    ventasTurno++; ingresosTurno += mf;
                    lblVentas.setText(String.format("Ventas: %d | Q%.2f",
                            ventasTurno, ingresosTurno));
                    log(String.format("Venta: %s → Q%.2f [%s] | %s",
                            producto, mf, metodo, pacienteActual.getNombre()));
                    actualizarColas(ack);
                    limpiarFormulario();
                    atendiendoAhora = false; pacienteActual = null;
                    btnAtender.setEnabled(true); btnCerrarVenta.setEnabled(false);
                });
            } catch (IOException | ClassNotFoundException e) {
                SwingUtilities.invokeLater(() -> log("Error: " + e.getMessage()));
            } finally {
                if (atencionLock.isHeldByCurrentThread()) atencionLock.unlock();
            }
        }, "CierrePC5").start();
    }
    private void iniciarCrono() {
        segundos = 0;
        timerCrono = new Timer(1000, e -> {
            segundos++;
            lblCronometro.setText(fmt(segundos));
            lblCronometro.setForeground(segundos > 180 ? ROJO_BTN : HDR_ACENTO);
        });
        timerCrono.start();
    }
    private void detenerCrono() {
        if (timerCrono != null && timerCrono.isRunning()) timerCrono.stop();
        lblCronometro.setForeground(HDR_ACENTO);
    }
    private String fmt(int s) { return String.format("%02d:%02d", s / 60, s % 60); }
    private void mostrarPaciente(Usuario u) {
        lblTicket.setText("#" + u.getTicket()); lblDpi.setText(u.getDpi());
        lblNombre.setText(u.getNombre());
        String mot = u.getMotivo();
        lblServicio.setText(mot.length() > 42 ? mot.substring(0, 42) + "…" : mot);
    }
    private void limpiarFormulario() {
        lblTicket.setText("—"); lblDpi.setText("—"); lblNombre.setText("—");
        lblServicio.setText("—"); txtProducto.setText(""); txtMonto.setText("");
        lblCronometro.setText("00:00"); lblCronometro.setForeground(HDR_ACENTO);
    }
    private void actualizarColas(MensajeSocket m) {
        lblGeneral.setText("General: " + m.getTotalEnCola());
        lblPrioritaria.setText("Prior: " + m.getTotalPrioritaria());
    }
    private synchronized void enviar(MensajeSocket m) throws IOException {
        salida.writeObject(m); salida.flush(); salida.reset();
    }
    private void log(String msg) {
        SwingUtilities.invokeLater(() -> {
            String ts = java.time.LocalTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
            areaLog.append("[" + ts + "] " + msg + "\n");
            areaLog.setCaretPosition(areaLog.getDocument().getLength());
        });
    }
    private void filaForm(JPanel p, GridBagConstraints g, int row,
                           String lbl, JComponent c) {
        g.weightx = 0; g.gridx = 0; g.gridy = row;
        JLabel l = eti(lbl); p.add(l, g);
        g.gridx = 1; g.weightx = 1; p.add(c, g);
    }
    private JLabel eti(String t) {
        JLabel l = new JLabel(t); l.setFont(new Font("Monospaced", Font.BOLD, 13));
        l.setForeground(TXT_SEC); return l;
    }
    private JLabel dato(String t) {
        JLabel l = new JLabel(t); l.setFont(new Font("Monospaced", Font.BOLD, 14));
        l.setForeground(TXT_PRIMO); return l;
    }
    private JLabel badge(String t, Color fg, Color bg) {
        JLabel l = new JLabel(t); l.setFont(new Font("Monospaced", Font.BOLD, 12));
        l.setForeground(fg); l.setBackground(bg); l.setOpaque(true);
        l.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10)); return l;
    }
    private void estilizarCampo(JTextField f) {
        f.setBackground(PANEL_BG); f.setForeground(TXT_PRIMO); f.setCaretColor(TXT_PRIMO);
        f.setFont(new Font("Monospaced", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
    }
    private void estilizarCampoOscuro(JTextField f) {
        f.setBackground(new Color(10, 30, 80)); f.setForeground(Color.WHITE);
        f.setCaretColor(Color.WHITE); f.setFont(new Font("Monospaced", Font.PLAIN, 12));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(HDR_ACENTO),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
    }
    private void estilizarCombo(JComboBox<String> c) {
        c.setBackground(PANEL_BG); c.setForeground(TXT_PRIMO);
        c.setFont(new Font("Monospaced", Font.PLAIN, 13));
    }
    private JButton boton(String t, Color bg, Color fg) {
        JButton b = new JButton(t); b.setBackground(bg); b.setForeground(fg);
        b.setFont(new Font("Monospaced", Font.BOLD, 13)); b.setFocusPainted(false);
        b.setBorderPainted(false); b.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setOpaque(true); return b;
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new InterfazVentas().setVisible(true));
    }
}