package clientes;
import modelos.Usuario;
import protocolo.MensajeSocket;
import java.io.*;
import java.net.Socket;
import java.util.concurrent.locks.ReentrantLock;
import javax.swing.*;
import java.awt.*;
public class InterfazAtencion extends JFrame {
    private final String               ventanilla;
    private final MensajeSocket.Origen origen;
    private Socket             socket;
    private ObjectOutputStream salida;
    private ObjectInputStream  entrada;
    private volatile boolean   conectado      = false;
    private Usuario            pacienteActual = null;
    private final ReentrantLock atencionLock  = new ReentrantLock();
    private volatile boolean   atendiendoAhora = false;
    private Timer  timerCrono;
    private int    segundos = 0;
    private JTextField   txtIp, txtMedicamentos, txtObservaciones;
    private JButton      btnConectar, btnAtender, btnFinalizar;
    private JLabel       lblEstado, lblCronometro, lblCronoTit;
    private JLabel       lblTicket, lblNombre, lblDpi, lblServicio, lblTipo;
    private JLabel       lblGeneral, lblPrioritaria;
    private JTextArea    areaLog;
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
    private static final Color VERDE_BTN  = new Color(22, 163,  74);
    private static final Color ROJO_BTN   = new Color(220,  38,  38);
    private static final Color AMBAR      = new Color(251, 191,  36);
    private static final Color AMBAR_BG   = new Color( 40,  30,   5);
    public InterfazAtencion(String ventanilla, MensajeSocket.Origen origen) {
        super(ventanilla + " — Dispensación de Medicamentos | Farmacia UMG");
        this.ventanilla = ventanilla;
        this.origen     = origen;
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
        JLabel cruz = new JLabel("✚");
        cruz.setFont(new Font("Serif", Font.BOLD, 36));
        cruz.setForeground(HDR_ACENTO);
        JPanel t = new JPanel(new GridLayout(2, 1, 0, 3));
        t.setOpaque(false);
        JLabel n = new JLabel("FARMACIA UMG");
        n.setFont(new Font("Monospaced", Font.BOLD, 20));
        n.setForeground(HDR_TEXTO);
        JLabel s = new JLabel(ventanilla + " — Ventanilla de Dispensación de Medicamentos");
        s.setFont(new Font("Monospaced", Font.PLAIN, 12));
        s.setForeground(HDR_SUBTXT);
        t.add(n); t.add(s);
        izq.add(cruz); izq.add(t);
        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
        der.setOpaque(false);
        JLabel lIp = new JLabel("IP Servidor:");
        lIp.setFont(new Font("Monospaced", Font.BOLD, 12));
        lIp.setForeground(HDR_SUBTXT);
        txtIp = new JTextField("127.0.0.1", 13); estilizarCampoOscuro(txtIp);
        btnConectar = boton("Conectar", VERDE_BTN, Color.WHITE);
        lblEstado   = badge("● Desconectado", new Color(252, 165, 165), new Color(80, 20, 20));
        lblGeneral     = badge("General: -",    TXT_SEC, PANEL_BG);
        lblPrioritaria = badge("Prioritarios: -", AMBAR, AMBAR_BG);
        btnConectar.addActionListener(e -> toggleConexion());
        for (JComponent c : new JComponent[]{lIp, txtIp, btnConectar, lblEstado, lblGeneral, lblPrioritaria})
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
        lblCronoTit = new JLabel("Tiempo de atención", JLabel.CENTER);
        lblCronoTit.setFont(new Font("Monospaced", Font.PLAIN, 13));
        lblCronoTit.setForeground(TXT_SEC);
        panelCrono.add(lblCronometro, BorderLayout.CENTER);
        panelCrono.add(lblCronoTit,   BorderLayout.SOUTH);
        JPanel bots = new JPanel(new GridLayout(2, 1, 0, 10));
        bots.setOpaque(false);
        btnAtender   = boton("▶  LLAMAR SIGUIENTE", VERDE_BTN, Color.WHITE);
        btnFinalizar = boton("■  FINALIZAR ATENCIÓN", ROJO_BTN, Color.WHITE);
        btnAtender.setFont(new Font("Monospaced", Font.BOLD, 15));
        btnFinalizar.setFont(new Font("Monospaced", Font.BOLD, 15));
        btnFinalizar.setEnabled(false);
        btnAtender.setEnabled(false);
        bots.add(btnAtender); bots.add(btnFinalizar);
        btnAtender.addActionListener(e -> solicitarSiguiente());
        btnFinalizar.addActionListener(e -> finalizar());
        izq.add(panelCrono, BorderLayout.NORTH);
        izq.add(bots,       BorderLayout.CENTER);
        JPanel der = new JPanel(new BorderLayout(0, 14));
        der.setOpaque(false);
        JPanel ficha = new JPanel(new GridLayout(5, 2, 12, 10));
        ficha.setBackground(CARD_BG);
        ficha.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, HDR_ACENTO),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)));
        lblTicket  = dato("—"); lblNombre  = dato("—");
        lblDpi     = dato("—"); lblServicio = dato("—");
        lblTipo    = dato("—");
        ficha.add(eti("N° Turno:"));   ficha.add(lblTicket);
        ficha.add(eti("DPI:"));        ficha.add(lblDpi);
        ficha.add(eti("Paciente:"));   ficha.add(lblNombre);
        ficha.add(eti("Servicio:"));   ficha.add(lblServicio);
        ficha.add(eti("Cola:"));       ficha.add(lblTipo);
        JPanel campos = new JPanel(new GridLayout(4, 1, 0, 8));
        campos.setOpaque(false);
        campos.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        JLabel lMed = eti("Medicamentos / productos entregados:");
        txtMedicamentos = new JTextField(); estilizarCampo(txtMedicamentos);
        JLabel lObs = eti("Observaciones de la atención:");
        txtObservaciones = new JTextField(); estilizarCampo(txtObservaciones);
        campos.add(lMed); campos.add(txtMedicamentos);
        campos.add(lObs); campos.add(txtObservaciones);
        der.add(ficha,  BorderLayout.NORTH);
        der.add(campos, BorderLayout.CENTER);
        p.add(izq, BorderLayout.WEST);
        p.add(der, BorderLayout.CENTER);
        return p;
    }
    private JPanel crearLog() {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setBackground(BODY_BG);
        p.setBorder(BorderFactory.createEmptyBorder(4, 22, 14, 22));
        p.setPreferredSize(new Dimension(0, 140));
        JLabel l = new JLabel("Registro de actividad — " + ventanilla);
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
                        log("Conectado como " + ventanilla);
                    });
                } catch (IOException e) {
                    SwingUtilities.invokeLater(() -> log("Error: " + e.getMessage()));
                }
            }, "Cx-" + ventanilla).start();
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
        if (!atencionLock.tryLock()) { log("Finalice la atención actual primero."); return; }
        new Thread(() -> {
            try {
                enviar(MensajeSocket.solicitarSiguiente(origen));
                MensajeSocket resp = (MensajeSocket) entrada.readObject();
                SwingUtilities.invokeLater(() -> {
                    if (resp.getTipo() == MensajeSocket.TipoMensaje.USUARIO_ASIGNADO) {
                        pacienteActual  = resp.getUsuario();
                        atendiendoAhora = true;
                        mostrarPaciente(pacienteActual);
                        iniciarCrono();
                        actualizarColas(resp);
                        btnAtender.setEnabled(false);
                        btnFinalizar.setEnabled(true);
                        log("Atendiendo: " + pacienteActual.getNombre()
                                + " | Turno #" + pacienteActual.getTicket());
                    } else {
                        atencionLock.unlock();
                        log("No hay pacientes en espera.");
                        JOptionPane.showMessageDialog(InterfazAtencion.this,
                                "No hay pacientes en la cola.", "Cola vacía",
                                JOptionPane.INFORMATION_MESSAGE);
                    }
                });
            } catch (IOException | ClassNotFoundException e) {
                atencionLock.unlock();
                SwingUtilities.invokeLater(() -> log("Error: " + e.getMessage()));
            }
        }, "Sol-" + ventanilla).start();
    }
    private void finalizar() {
        if (pacienteActual == null) return;
        detenerCrono();
        pacienteActual.setVentanilla(ventanilla);
        String meds = txtMedicamentos.getText().trim();
        String obs  = txtObservaciones.getText().trim();
        String det  = pacienteActual.getMotivo();
        if (!meds.isEmpty()) det += " | Entregado: " + meds;
        if (!obs.isEmpty())  det += " | OBS: " + obs;
        pacienteActual.setMotivo(det);
        new Thread(() -> {
            try {
                enviar(MensajeSocket.finalizarAtencion(pacienteActual, origen));
                MensajeSocket ack = (MensajeSocket) entrada.readObject();
                SwingUtilities.invokeLater(() -> {
                    log("Dispensación finalizada: " + pacienteActual.getNombre()
                            + " | Duración: " + fmt(segundos)
                            + " | ➡ Pasado a cola de CAJA (PC5)");
                    actualizarColas(ack);
                    limpiarFicha();
                    atendiendoAhora = false; pacienteActual = null;
                    txtMedicamentos.setText(""); txtObservaciones.setText("");
                    btnAtender.setEnabled(true); btnFinalizar.setEnabled(false);
                });
            } catch (IOException | ClassNotFoundException e) {
                SwingUtilities.invokeLater(() -> log("Error finalizando: " + e.getMessage()));
            } finally {
                if (atencionLock.isHeldByCurrentThread()) atencionLock.unlock();
            }
        }, "Fin-" + ventanilla).start();
    }
    private void iniciarCrono() {
        segundos = 0;
        timerCrono = new Timer(1000, e -> {
            segundos++;
            lblCronometro.setText(fmt(segundos));
            lblCronometro.setForeground(segundos > 300 ? ROJO_BTN : HDR_ACENTO);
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
        boolean prio = u.isEsPrioritario();
        lblTipo.setText(prio ? "⭐  PREFERENCIAL" : "General");
        lblTipo.setForeground(prio ? AMBAR : HDR_ACENTO);
    }
    private void limpiarFicha() {
        lblTicket.setText("—"); lblDpi.setText("—"); lblNombre.setText("—");
        lblServicio.setText("—"); lblTipo.setText("—");
        lblTipo.setForeground(TXT_SEC); lblCronometro.setText("00:00");
    }
    private void actualizarColas(MensajeSocket m) {
        lblGeneral.setText("General: " + m.getTotalEnCola());
        lblPrioritaria.setText("Prioritarios: " + m.getTotalPrioritaria());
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
    private JButton boton(String t, Color bg, Color fg) {
        JButton b = new JButton(t); b.setBackground(bg); b.setForeground(fg);
        b.setFont(new Font("Monospaced", Font.BOLD, 13)); b.setFocusPainted(false);
        b.setBorderPainted(false); b.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 18));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setOpaque(true); return b;
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
            new InterfazAtencion("PC3", MensajeSocket.Origen.PC3_ATENCION_A).setVisible(true));
    }
    public static void mainPC4(String[] args) {
        SwingUtilities.invokeLater(() ->
            new InterfazAtencion("PC4", MensajeSocket.Origen.PC4_ATENCION_B).setVisible(true));
    }
}