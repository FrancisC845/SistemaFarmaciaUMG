package clientes;

import modelos.Usuario;
import protocolo.MensajeSocket;
import java.io.*;
import java.net.Socket;
import javax.swing.*;
import java.awt.*;

public class InterfazRegistro extends JFrame {

    private Socket       socket;
    private ObjectOutputStream salida;
    private ObjectInputStream  entrada;
    private volatile boolean   conectado = false;
    private int                turnosHoy = 0;

    private JTextField    txtIp, txtDpi, txtNombre;
    private JComboBox<String> cbServicio;
    private JCheckBox      chkPrioritario;
    private JButton        btnConectar, btnRegistrar, btnLimpiar;
    private JLabel         lblEstado, lblTicket, lblTurnosHoy;
    private JTextArea      areaLog;

    private static final Color HDR_BG     = new Color(10, 80, 40);
    private static final Color HDR_ACENTO = new Color(52, 211, 153);
    private static final Color HDR_TEXTO  = Color.WHITE;
    private static final Color HDR_SUBTXT = new Color(167, 243, 208);
    private static final Color BODY_BG    = new Color(15,  23,  42);
    private static final Color PANEL_BG   = new Color(22,  34,  62);
    private static final Color CARD_BG    = new Color(30,  46,  80);
    private static final Color BORDE      = new Color(51,  75, 120);
    private static final Color TXT_PRIMO  = Color.WHITE;
    private static final Color TXT_SEC    = new Color(186, 214, 255);
    private static final Color TXT_MUTED  = new Color(120, 150, 200);
    private static final Color VERDE_BTN  = new Color(22, 163,  74);
    private static final Color ROJO_BTN   = new Color(220,  38,  38);
    private static final Color AMBAR      = new Color(251, 191,  36);
    private static final Color AMBAR_BG   = new Color( 40,  30,    5);

    private static final String[] SERVICIOS = {
        "Dispensación con receta médica",
        "Venta de medicamento sin receta",
        "Consulta de precio / disponibilidad",
        "Entrega de pedido reservado",
        "Devolución o cambio de producto",
        "Consulta farmacéutica",
        "Pago en caja",
        "Otro servicio"
    };

    public InterfazRegistro() {
        super("PC2 — Recepción de Pacientes | Farmacia UMG");
        construirUI();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }

    private void construirUI() {
        getContentPane().setBackground(BODY_BG);
        setLayout(new BorderLayout(0, 0));
        add(crearEncabezado(), BorderLayout.NORTH);
        add(crearCuerpo(),      BorderLayout.CENTER);
        add(crearLog(),         BorderLayout.SOUTH);
    }

    private JPanel crearEncabezado() {
        JPanel p = new JPanel(new BorderLayout(20, 0));
        p.setBackground(HDR_BG);
        p.setBorder(BorderFactory.createEmptyBorder(14, 26, 14, 26));

        JPanel izq = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        izq.setOpaque(false);
        JLabel cruz = new JLabel("✚");
        cruz.setFont(new Font("Serif", Font.BOLD, 36));
        cruz.setForeground(HDR_ACENTO);
        JPanel t = new JPanel(new GridLayout(2, 1, 0, 3));
        t.setOpaque(false);
        JLabel n = new JLabel("FARMACIA UMG");
        n.setFont(new Font("Monospaced", Font.BOLD, 20));
        n.setForeground(HDR_TEXTO);
        JLabel s = new JLabel("PC2 — Módulo de Recepción y Asignación de Turno");
        s.setFont(new Font("Monospaced", Font.PLAIN, 12));
        s.setForeground(HDR_SUBTXT);
        t.add(n); t.add(s);
        izq.add(cruz); izq.add(t);

        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
        der.setOpaque(false);
        JLabel lIp = new JLabel("IP Servidor:");
        lIp.setFont(new Font("Monospaced", Font.BOLD, 12));
        lIp.setForeground(HDR_SUBTXT);
        txtIp = new JTextField("127.0.0.1", 13);
        estilizarCampoOscuro(txtIp);
        btnConectar = boton("Conectar", VERDE_BTN, Color.WHITE);
        lblEstado = badge("● Desconectado", new Color(252, 165, 165), new Color(80, 20, 20));
        btnConectar.addActionListener(e -> toggleConexion());
        der.add(lIp); der.add(txtIp); der.add(btnConectar); der.add(lblEstado);

        p.add(izq, BorderLayout.WEST);
        p.add(der, BorderLayout.EAST);
        return p;
    }

    private JPanel crearCuerpo() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(BODY_BG);

        JPanel tarjeta = new JPanel(new BorderLayout(0, 0));
        tarjeta.setBackground(PANEL_BG);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE, 1),
                BorderFactory.createEmptyBorder(30, 40, 30, 40)));
        tarjeta.setPreferredSize(new Dimension(720, 560));

        JPanel panelTicket = new JPanel(new BorderLayout(0, 6));
        panelTicket.setBackground(CARD_BG);
        panelTicket.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, HDR_ACENTO),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)));
        lblTicket = new JLabel("Asigne el primer turno del día", JLabel.CENTER);
        lblTicket.setFont(new Font("Monospaced", Font.BOLD, 24));
        lblTicket.setForeground(HDR_ACENTO);
        lblTurnosHoy = new JLabel("Turnos asignados hoy: 0", JLabel.CENTER);
        lblTurnosHoy.setFont(new Font("Monospaced", Font.PLAIN, 13));
        lblTurnosHoy.setForeground(TXT_SEC);
        panelTicket.add(lblTicket,    BorderLayout.CENTER);
        panelTicket.add(lblTurnosHoy, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(22, 0, 16, 0));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 6, 8, 6);
        g.fill   = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;

        txtDpi    = new JTextField(); estilizarCampo(txtDpi);
        txtNombre = new JTextField(); estilizarCampo(txtNombre);
        cbServicio = new JComboBox<>(SERVICIOS); estilizarCombo(cbServicio);

        chkPrioritario = new JCheckBox("  Atención preferencial  (adulto mayor / embarazada / discapacidad)");
        chkPrioritario.setFont(new Font("Monospaced", Font.BOLD, 13));
        chkPrioritario.setForeground(AMBAR);
        chkPrioritario.setBackground(AMBAR_BG);
        chkPrioritario.setOpaque(true);
        chkPrioritario.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(120, 90, 10)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        fila(form, g, 0, "DPI / CUI del paciente:", txtDpi);
        fila(form, g, 1, "Nombre completo:",        txtNombre);
        fila(form, g, 2, "Servicio requerido:",     cbServicio);
        g.gridx = 0; g.gridy = 3; g.gridwidth = 2;
        form.add(chkPrioritario, g);

        JPanel bots = new JPanel(new GridLayout(1, 2, 16, 0));
        bots.setOpaque(false);
        bots.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        btnRegistrar = boton("✔   ASIGNAR TURNO", VERDE_BTN, Color.WHITE);
        btnRegistrar.setFont(new Font("Monospaced", Font.BOLD, 15));
        btnRegistrar.setEnabled(false);
        btnLimpiar   = boton("↺   Limpiar", CARD_BG, TXT_SEC);
        bots.add(btnRegistrar); bots.add(btnLimpiar);
        g.gridy = 4;
        form.add(bots, g);

        btnRegistrar.addActionListener(e -> registrar());
        btnLimpiar.addActionListener(e -> limpiar());
        txtDpi.addActionListener(e -> txtNombre.requestFocus());
        txtNombre.addActionListener(e -> registrar());

        tarjeta.add(panelTicket, BorderLayout.NORTH);
        tarjeta.add(form,         BorderLayout.CENTER);

        p.add(tarjeta);
        return p;
    }

    private JPanel crearLog() {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setBackground(BODY_BG);
        p.setBorder(BorderFactory.createEmptyBorder(4, 18, 14, 18));
        p.setPreferredSize(new Dimension(0, 140));
        JLabel l = new JLabel("Registro de operaciones");
        l.setFont(new Font("Monospaced", Font.BOLD, 12));
        l.setForeground(TXT_SEC);
        areaLog = new JTextArea();
        areaLog.setEditable(false);
        areaLog.setBackground(new Color(8, 15, 30));
        areaLog.setForeground(new Color(134, 239, 172));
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
            String ip = txtIp.getText().trim();
            new Thread(() -> {
                try {
                    socket = new Socket(ip, 9090);
                    salida = new ObjectOutputStream(socket.getOutputStream());
                    salida.flush();
                    entrada = new ObjectInputStream(socket.getInputStream());
                    conectado = true;
                    SwingUtilities.invokeLater(() -> {
                        lblEstado.setText("● Conectado");
                        lblEstado.setForeground(new Color(134, 239, 172));
                        lblEstado.setBackground(new Color(5, 46, 22));
                        btnConectar.setText("Desconectar");
                        btnRegistrar.setEnabled(true);
                        log("Conectado al servidor " + ip + ":9090");
                    });
                } catch (IOException e) {
                    SwingUtilities.invokeLater(() -> log("Error conexión: " + e.getMessage()));
                }
            }, "ConexionPC2").start();
        } else {
            conectado = false;
            try { if (socket != null) socket.close(); } catch (IOException ignored) {}
            lblEstado.setText("● Desconectado");
            lblEstado.setForeground(new Color(252, 165, 165));
            lblEstado.setBackground(new Color(80, 20, 20));
            btnConectar.setText("Conectar");
            btnRegistrar.setEnabled(false);
        }
    }

    private void registrar() {
        String dpi    = txtDpi.getText().trim();
        String nombre = txtNombre.getText().trim();
        String serv   = (String) cbServicio.getSelectedItem();
        if (dpi.isEmpty() || nombre.isEmpty()) {
            JOptionPane.showMessageDialog(this, "DPI y nombre son obligatorios.",
                    "Campos requeridos", JOptionPane.WARNING_MESSAGE); return;
        }
        if (!conectado) { log("Sin conexión al servidor."); return; }

        boolean prio = chkPrioritario.isSelected();
        Usuario u    = new Usuario(dpi, nombre, serv, prio);

        new Thread(() -> {
            try {
                MensajeSocket msg = MensajeSocket.registrar(u, MensajeSocket.Origen.PC2_REGISTRO);
                synchronized (salida) { salida.writeObject(msg); salida.flush(); salida.reset(); }
                MensajeSocket resp = (MensajeSocket) entrada.readObject();
                SwingUtilities.invokeLater(() -> {
                    if (resp.isExitoso()) {
                        turnosHoy++;
                        lblTicket.setText("🎫  TURNO  #" + u.getTicket() + (prio ? "  ⭐ PREFERENCIAL" : ""));
                        lblTicket.setForeground(prio ? AMBAR : HDR_ACENTO);
                        lblTurnosHoy.setText("Turnos asignados hoy: " + turnosHoy);
                        log("Turno #" + u.getTicket() + " → " + nombre
                                + (prio ? " [PREFERENCIAL]" : "") + "  |  " + serv);
                        limpiar();
                    }
                });
            } catch (IOException | ClassNotFoundException e) {
                SwingUtilities.invokeLater(() -> log("Error envío: " + e.getMessage()));
            }
        }, "EnvioPC2").start();
    }

    private void limpiar() {
        txtDpi.setText(""); txtNombre.setText("");
        cbServicio.setSelectedIndex(0);
        chkPrioritario.setSelected(false);
        txtDpi.requestFocus();
    }

    private void fila(JPanel p, GridBagConstraints g, int fila, String lbl, JComponent c) {
        g.gridwidth = 1; g.weightx = 0; g.gridx = 0; g.gridy = fila;
        JLabel l = new JLabel(lbl);
        l.setFont(new Font("Monospaced", Font.BOLD, 13));
        l.setForeground(TXT_SEC);
        p.add(l, g);
        g.gridx = 1; g.weightx = 1; p.add(c, g);
    }

    private void estilizarCampo(JTextField f) {
        f.setBackground(CARD_BG); f.setForeground(TXT_PRIMO); f.setCaretColor(TXT_PRIMO);
        f.setFont(new Font("Monospaced", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
    }

    private void estilizarCampoOscuro(JTextField f) {
        f.setBackground(new Color(5, 46, 22)); f.setForeground(Color.WHITE);
        f.setCaretColor(Color.WHITE); f.setFont(new Font("Monospaced", Font.PLAIN, 12));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(HDR_ACENTO),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
    }

    private void estilizarCombo(JComboBox<String> c) {
        c.setBackground(CARD_BG); 
        c.setForeground(Color.BLACK);
        c.setFont(new Font("Monospaced", Font.PLAIN, 13));
        
        c.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                
                if (isSelected) {
                    setBackground(HDR_BG);
                    setForeground(Color.WHITE);
                } else {
                    setBackground(CARD_BG);
                    setForeground(TXT_PRIMO);
                }
                
                setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
                return this;
            }
        });
    }

    private JLabel badge(String txt, Color fg, Color bg) {
        JLabel l = new JLabel(txt);
        l.setFont(new Font("Monospaced", Font.BOLD, 12));
        l.setForeground(fg); l.setBackground(bg); l.setOpaque(true);
        l.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        return l;
    }

    private JButton boton(String txt, Color bg, Color fg) {
        JButton b = new JButton(txt);
        b.setBackground(bg); b.setForeground(fg);
        b.setFont(new Font("Monospaced", Font.BOLD, 13));
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true); return b;
    }

    private void log(String msg) {
        SwingUtilities.invokeLater(() -> {
            String ts = java.time.LocalTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
            areaLog.append("[" + ts + "] " + msg + "\n");
            areaLog.setCaretPosition(areaLog.getDocument().getLength());
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new InterfazRegistro().setVisible(true));
    }
}