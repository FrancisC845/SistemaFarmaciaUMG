package servidor;
import modelos.Usuario;
import persistencia.GestorPersistencia;
import persistencia.GestorPersistencia.ResultadoBusqueda;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
public class InterfazServidor extends JFrame {
    private GestorColas        gestor;
    private GestorPersistencia persistencia;
    private HiloServidor       hiloServidor;
    private JTable              tabla;
    private ModeloTablaServidor modeloTabla;
    private JTextArea           areaLog;
    private JLabel              lblEstado, lblGeneral, lblPrioritaria, lblClientes, lblCaja;
    private JButton             btnIniciar, btnDetener;
    private JTextField          txtBuscarDpi;
    private JTextArea           areaResultado;
    private static final Color HDR_BG     = new Color(10,  80,  40);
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
    private static final Color AZUL_BTN   = new Color(37,   99, 235);
    private static final Color AMBAR      = new Color(251, 191,  36);
    private static final Color AMBAR_BG   = new Color(40,  30,   5);
    private static final String ARCHIVO   = "farmacia_atenciones.txt";
    public InterfazServidor() {
        super("FARMACIA UMG — Gestión de Turnos | PC1 Servidor");
        gestor       = new GestorColas(ARCHIVO);
        persistencia = new GestorPersistencia(gestor.getArbol());
        inicializarUI();
        configurarObservador();
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { confirmarSalida(); }
        });
    }
    private void inicializarUI() {
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setUndecorated(false);   
        getContentPane().setBackground(BODY_BG);
        setLayout(new BorderLayout(0, 0));
        add(crearEncabezado(),   BorderLayout.NORTH);
        add(crearCentro(),       BorderLayout.CENTER);
        add(crearLog(),          BorderLayout.SOUTH);
        add(crearPanelDerecho(), BorderLayout.EAST);
    }
    private JPanel crearEncabezado() {
        JPanel p = new JPanel(new BorderLayout(20, 0));
        p.setBackground(HDR_BG);
        p.setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));
        JPanel izq = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        izq.setOpaque(false);
        JLabel cruz = new JLabel("✚");
        cruz.setFont(new Font("Serif", Font.BOLD, 38));
        cruz.setForeground(HDR_ACENTO);
        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 3));
        textos.setOpaque(false);
        JLabel nombre = new JLabel("FARMACIA UMG");
        nombre.setFont(new Font("Monospaced", Font.BOLD, 22));
        nombre.setForeground(HDR_TEXTO);                 
        JLabel sub = new JLabel("Sistema de Gestión de Turnos  ·  PC1 Servidor Central  ·  Puerto 9090");
        sub.setFont(new Font("Monospaced", Font.PLAIN, 12));
        sub.setForeground(HDR_SUBTXT);                   
        textos.add(nombre); textos.add(sub);
        izq.add(cruz); izq.add(textos);
        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 4));
        der.setOpaque(false);
        lblEstado      = badge("● INACTIVO",    new Color(252, 165, 165), new Color(80, 20, 20));
        lblGeneral     = badge("General: 0",     HDR_TEXTO,  HDR_BG);
        lblPrioritaria = badge("Prioritarios: 0", AMBAR,     AMBAR_BG);
        lblCaja        = badge("Caja: 0",        new Color(147, 197, 253), new Color(10, 30, 80));
        lblClientes    = badge("Módulos: 0",     TXT_SEC,   PANEL_BG);
        btnIniciar = boton("▶  INICIAR", VERDE_BTN, Color.WHITE);
        btnDetener = boton("■  DETENER", ROJO_BTN,  Color.WHITE);
        btnDetener.setEnabled(false);
        btnIniciar.addActionListener(e -> iniciarServidor());
        btnDetener.addActionListener(e -> detenerServidor());
        for (JComponent c : new JComponent[]{lblEstado, lblGeneral, lblPrioritaria, lblCaja, lblClientes, btnIniciar, btnDetener})
            der.add(c);
        p.add(izq, BorderLayout.WEST);
        p.add(der, BorderLayout.EAST);
        return p;
    }
    private JPanel crearCentro() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(BODY_BG);
        p.setBorder(BorderFactory.createEmptyBorder(14, 18, 6, 10));
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(CARD_BG);
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, HDR_ACENTO),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)));
        JLabel tit = new JLabel("Cola de Espera — Actualización en Tiempo Real");
        tit.setFont(new Font("Monospaced", Font.BOLD, 14));
        tit.setForeground(HDR_ACENTO);                   
        barra.add(tit, BorderLayout.WEST);
        modeloTabla = new ModeloTablaServidor();
        tabla = new JTable(modeloTabla);
        configurarTabla();
        JScrollPane sc = new JScrollPane(tabla);
        sc.setBorder(BorderFactory.createLineBorder(BORDE));
        sc.getViewport().setBackground(PANEL_BG);
        p.add(barra, BorderLayout.NORTH);
        p.add(sc,    BorderLayout.CENTER);
        return p;
    }
    private JPanel crearLog() {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setBackground(BODY_BG);
        p.setBorder(BorderFactory.createEmptyBorder(4, 18, 14, 10));
        p.setPreferredSize(new Dimension(0, 155));
        JLabel tit = new JLabel("Registro de Eventos del Sistema");
        tit.setFont(new Font("Monospaced", Font.BOLD, 12));
        tit.setForeground(TXT_SEC);                      
        areaLog = new JTextArea();
        areaLog.setEditable(false);
        areaLog.setBackground(new Color(8, 15, 30));
        areaLog.setForeground(new Color(134, 239, 172)); 
        areaLog.setFont(new Font("Monospaced", Font.PLAIN, 12));
        areaLog.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JScrollPane sc = new JScrollPane(areaLog);
        sc.setBorder(BorderFactory.createLineBorder(BORDE));
        p.add(tit, BorderLayout.NORTH);
        p.add(sc,  BorderLayout.CENTER);
        return p;
    }
    private JPanel crearPanelDerecho() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(PANEL_BG);
        p.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 18));
        p.setPreferredSize(new Dimension(320, 0));
        JLabel titPanel = new JLabel("Búsqueda de Paciente");
        titPanel.setFont(new Font("Monospaced", Font.BOLD, 14));
        titPanel.setForeground(HDR_ACENTO);              
        titPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE),
                BorderFactory.createEmptyBorder(0, 0, 8, 0)));
        JLabel lDpi = new JLabel("DPI del paciente:");
        lDpi.setFont(new Font("Monospaced", Font.BOLD, 12));
        lDpi.setForeground(TXT_SEC);                     
        txtBuscarDpi = new JTextField();
        estilizarCampo(txtBuscarDpi);
        txtBuscarDpi.addActionListener(e -> buscarDpi());
        JButton bBuscar  = boton("🔍  Buscar exacto",      AZUL_BTN,   Color.WHITE);
        JButton bPrefijo = boton("Buscar por prefijo",      CARD_BG,    TXT_SEC);
        JButton bTodos   = boton("Ver historial completo",  CARD_BG,    TXT_SEC);
        JButton bReporte = boton("📊  Reporte del día",     VERDE_BTN,  Color.WHITE);
        bBuscar.addActionListener(e -> buscarDpi());
        bPrefijo.addActionListener(e -> buscarPrefijo());
        bTodos.addActionListener(e -> verTodos());
        bReporte.addActionListener(e -> generarReporte());
        JPanel botones = new JPanel(new GridLayout(4, 1, 0, 7));
        botones.setOpaque(false);
        botones.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        for (JButton b : new JButton[]{bBuscar, bPrefijo, bTodos, bReporte})
            botones.add(b);
        areaResultado = new JTextArea();
        areaResultado.setEditable(false);
        areaResultado.setBackground(CARD_BG);
        areaResultado.setForeground(TXT_PRIMO);          
        areaResultado.setFont(new Font("Monospaced", Font.PLAIN, 12));
        areaResultado.setLineWrap(true); areaResultado.setWrapStyleWord(true);
        areaResultado.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane scR = new JScrollPane(areaResultado);
        scR.setBorder(BorderFactory.createLineBorder(BORDE));
        JPanel norte = new JPanel(new BorderLayout(0, 6));
        norte.setOpaque(false);
        norte.add(titPanel,  BorderLayout.NORTH);
        norte.add(lDpi,      BorderLayout.CENTER);
        JPanel campoYBots = new JPanel(new BorderLayout(0, 0));
        campoYBots.setOpaque(false);
        campoYBots.add(txtBuscarDpi, BorderLayout.NORTH);
        campoYBots.add(botones,      BorderLayout.CENTER);
        p.add(norte,      BorderLayout.NORTH);
        p.add(campoYBots, BorderLayout.CENTER);
        p.add(scR,        BorderLayout.SOUTH);
        scR.setPreferredSize(new Dimension(0, 340));
        return p;
    }
    private void configurarTabla() {
        tabla.setBackground(PANEL_BG);
        tabla.setForeground(TXT_PRIMO);                  
        tabla.setGridColor(BORDE);
        tabla.setFont(new Font("Monospaced", Font.PLAIN, 13));
        tabla.setRowHeight(30);
        tabla.setSelectionBackground(new Color(37, 99, 235, 80));
        tabla.setSelectionForeground(Color.WHITE);
        tabla.setShowHorizontalLines(true);
        tabla.setShowVerticalLines(false);
        tabla.getTableHeader().setBackground(HDR_BG);
        tabla.getTableHeader().setForeground(HDR_ACENTO); 
        tabla.getTableHeader().setFont(new Font("Monospaced", Font.BOLD, 13));
        int[] anchos = {60, 135, 155, 200, 115, 110, 155};
        for (int i = 0; i < anchos.length; i++)
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setBackground(row % 2 == 0 ? PANEL_BG : CARD_BG);
                setForeground(TXT_PRIMO);
                String tipo = String.valueOf(t.getValueAt(row, 4));
                if (tipo.contains("PRIOR")) {
                    setBackground(AMBAR_BG);
                    setForeground(AMBAR);               
                    setFont(getFont().deriveFont(Font.BOLD));
                }
                if (sel) { setBackground(new Color(37, 99, 235, 120)); setForeground(Color.WHITE); }
                return this;
            }
        };
        r.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < tabla.getColumnCount(); i++)
            tabla.getColumnModel().getColumn(i).setCellRenderer(r);
    }
    private void iniciarServidor() {
        appendLog(persistencia.cargarDesdeArchivo());
        hiloServidor = new HiloServidor(gestor, this::appendLog);
        Thread t = new Thread(hiloServidor, "HiloServidor");
        t.setDaemon(true); t.start();
        btnIniciar.setEnabled(false); btnDetener.setEnabled(true);
        actualizarBadgeEstado(true);
        appendLog("Sistema iniciado — Farmacia UMG lista para operar.");
        new Timer(2000, e -> {
            if (hiloServidor != null && hiloServidor.isCorriendo())
                lblClientes.setText("Módulos: " + hiloServidor.getClientesActivos());
        }).start();
    }
    private void detenerServidor() {
        if (hiloServidor != null) hiloServidor.detener();
        btnIniciar.setEnabled(true); btnDetener.setEnabled(false);
        actualizarBadgeEstado(false);
        appendLog("Sistema detenido.");
    }
    private void actualizarBadgeEstado(boolean activo) {
        if (activo) {
            lblEstado.setText("● ACTIVO :" + HiloServidor.PUERTO);
            lblEstado.setForeground(new Color(134, 239, 172));
            lblEstado.setBackground(new Color(5, 46, 22));
        } else {
            lblEstado.setText("● INACTIVO");
            lblEstado.setForeground(new Color(252, 165, 165));
            lblEstado.setBackground(new Color(80, 20, 20));
        }
    }
    private void configurarObservador() {
        gestor.agregarObservador(() -> SwingUtilities.invokeLater(() -> {
            modeloTabla.actualizar(
                    gestor.getColaGeneral().toArray(),
                    gestor.getColaPrioritaria().toArray(),
                    gestor.getColaCaja().toArray());
            lblGeneral.setText("General: "      + gestor.getTotalGeneral());
            lblPrioritaria.setText("Prioritarios: " + gestor.getTotalPrioritaria());
            lblCaja.setText("Caja: "            + gestor.getTotalCaja());
        }));
    }
    private void buscarDpi() {
        String dpi = txtBuscarDpi.getText().trim();
        if (dpi.isEmpty()) { areaResultado.setText("Ingrese un DPI."); return; }
        ResultadoBusqueda r = persistencia.buscarConMetricas(dpi);
        areaResultado.setText(r.formatoDetalle());
        appendLog("B+: DPI=" + dpi + (r.encontrado ? " → Encontrado" : " → No encontrado")
                + " | " + r.tiempoNs + "ns | " + r.comparaciones + " comp.");
    }
    private void buscarPrefijo() {
        String pref = txtBuscarDpi.getText().trim();
        if (pref.isEmpty()) { areaResultado.setText("Ingrese prefijo."); return; }
        List<Usuario> l = persistencia.buscarPorPrefijo(pref);
        StringBuilder sb = new StringBuilder("Prefijo '" + pref + "': " + l.size() + " resultado(s)\n─────────────────\n");
        for (Usuario u : l) sb.append("• ").append(u.getDpi()).append(" | ").append(u.getNombre()).append("\n");
        areaResultado.setText(sb.toString());
    }
    private void verTodos() {
        List<Usuario> t = persistencia.obtenerTodos();
        StringBuilder sb = new StringBuilder("Historial: " + t.size() + " registros\n─────────────────\n");
        for (Usuario u : t) sb.append(u.getDpi()).append(" | ").append(u.getNombre()).append(" | T#").append(u.getTicket()).append("\n");
        areaResultado.setText(sb.toString());
    }
    private void generarReporte() {
        String rep = persistencia.generarReporteDiario();
        areaResultado.setText(rep);
        appendLog("Reporte del día generado → reporte_diario.txt");
        JOptionPane.showMessageDialog(this, "Reporte guardado en: reporte_diario.txt",
                "Reporte diario", JOptionPane.INFORMATION_MESSAGE);
    }
    public void appendLog(String msg) {
        SwingUtilities.invokeLater(() -> {
            String ts = java.time.LocalTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
            areaLog.append("[" + ts + "] " + msg + "\n");
            areaLog.setCaretPosition(areaLog.getDocument().getLength());
        });
    }
    private JLabel badge(String txt, Color fg, Color bg) {
        JLabel l = new JLabel(txt);
        l.setFont(new Font("Monospaced", Font.BOLD, 12));
        l.setForeground(fg);
        l.setBackground(bg);
        l.setOpaque(true);
        l.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        return l;
    }
    private void estilizarCampo(JTextField f) {
        f.setBackground(CARD_BG);
        f.setForeground(TXT_PRIMO);                      
        f.setCaretColor(TXT_PRIMO);
        f.setFont(new Font("Monospaced", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
    }
    private JButton boton(String txt, Color bg, Color fg) {
        JButton b = new JButton(txt);
        b.setBackground(bg); b.setForeground(fg);
        b.setFont(new Font("Monospaced", Font.BOLD, 12));
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        return b;
    }
    private void confirmarSalida() {
        int r = JOptionPane.showConfirmDialog(this,
                "¿Cerrar el sistema?\nSe generará el reporte diario automáticamente.",
                "Cerrar — Farmacia UMG", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r == JOptionPane.YES_OPTION) {
            persistencia.generarReporteDiario();
            detenerServidor();
            dispose(); System.exit(0);
        }
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) {}
            new InterfazServidor().setVisible(true);
        });
    }
}