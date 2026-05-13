import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class Lanzador extends JFrame {

    private static final Color HDR_BG     = new Color(10, 80, 40);
    private static final Color HDR_ACENTO = new Color(52, 211, 153);
    private static final Color HDR_SUBTXT = new Color(167, 243, 208);
    private static final Color BODY_BG    = new Color(15,  23,  42);
    private static final Color PANEL_BG   = new Color(22,  34,  62);
    private static final Color CARD_BG    = new Color(30,  46,  80);
    private static final Color BORDE      = new Color(51,  75, 120);
    private static final Color TXT_PRIMO  = Color.WHITE;
    private static final Color TXT_SEC    = new Color(186, 214, 255);
    private static final Color TXT_MUTED  = new Color(120, 150, 200);
    private static final Color VERDE_BTN  = new Color(22, 163,  74);
    private static final Color AZUL_BTN   = new Color(37,  99, 235);
    private static final Color VIOLETA    = new Color(109,  40, 217);
    private static final Color ROJO_BTN   = new Color(220,  38,  38);
    private static final Color AMBAR      = new Color(251, 191,  36);

    public Lanzador() {
        super("Farmacia UMG — Sistema de Gestión de Turnos");
        construirUI();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }

    private void construirUI() {
        getContentPane().setBackground(BODY_BG);
        setLayout(new BorderLayout(0, 0));
        add(crearEncabezado(), BorderLayout.NORTH);
        add(crearCuerpo(),     BorderLayout.CENTER);
        add(crearPie(),        BorderLayout.SOUTH);
    }

    private JPanel crearEncabezado() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(HDR_BG);
        p.setBorder(BorderFactory.createEmptyBorder(28, 40, 28, 40));

        JPanel centro = new JPanel(new GridLayout(3, 1, 0, 6));
        centro.setOpaque(false);

        JPanel fila1 = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        fila1.setOpaque(false);
        JLabel cruz = new JLabel("✚");
        cruz.setFont(new Font("Serif", Font.BOLD, 48));
        cruz.setForeground(HDR_ACENTO);
        JLabel nom = new JLabel("FARMACIA UMG");
        nom.setFont(new Font("Monospaced", Font.BOLD, 36));
        nom.setForeground(Color.WHITE);                  
        fila1.add(cruz); fila1.add(nom);

        JLabel sub = new JLabel("Sistema Distribuido de Gestión de Turnos",
                JLabel.CENTER);
        sub.setFont(new Font("Monospaced", Font.PLAIN, 16));
        sub.setForeground(HDR_SUBTXT);                   

        JLabel ver = new JLabel("Seleccione el módulo a ejecutar en esta PC",
                JLabel.CENTER);
        ver.setFont(new Font("Monospaced", Font.PLAIN, 13));
        ver.setForeground(new Color(110, 231, 183));

        centro.add(fila1); centro.add(sub); centro.add(ver);
        p.add(centro, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearCuerpo() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(BODY_BG);

        JPanel grid = new JPanel(new GridLayout(1, 5, 16, 0));
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createEmptyBorder(30, 36, 20, 36));

        grid.add(tarjeta(
                "PC1",
                "Servidor Central",
                "Puerto 9090\nGestión de colas\nÁrbol B+ historial\nReporte diario",
                VERDE_BTN,
                "✚",
                () -> { new servidor.InterfazServidor().setVisible(true); dispose(); }
        ));
        grid.add(tarjeta(
                "PC2",
                "Recepción",
                "Registro de pacientes\nAsignación de turno\nCola preferencial\nTicket imprimible",
                HDR_ACENTO,
                "📋",
                () -> { new clientes.InterfazRegistro().setVisible(true); dispose(); }
        ));
        grid.add(tarjeta(
                "PC3",
                "Ventanilla A",
                "Dispensación\nCronómetro atención\nReentrantLock\nRegistro medicamentos",
                AZUL_BTN,
                "💊",
                () -> { new clientes.InterfazAtencion("PC3",
                        protocolo.MensajeSocket.Origen.PC3_ATENCION_A).setVisible(true);
                        dispose(); }
        ));
        grid.add(tarjeta(
                "PC4",
                "Ventanilla B",
                "Dispensación\nCronómetro atención\nReentrantLock\nRegistro medicamentos",
                VIOLETA,
                "💊",
                () -> { new clientes.InterfazAtencion("PC4",
                        protocolo.MensajeSocket.Origen.PC4_ATENCION_B).setVisible(true);
                        dispose(); }
        ));
        grid.add(tarjeta(
                "PC5",
                "Caja / Ventas",
                "Ventas sin receta\nCobro con método pago\nContador de ingresos\nRegistro de turno",
                ROJO_BTN,
                "💰",
                () -> { new clientes.InterfazVentas().setVisible(true); dispose(); }
        ));

        p.add(grid);
        return p;
    }

    private JPanel tarjeta(String pc, String titulo, String descripcion,
                           Color color, String icono, Runnable accion) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE, 1),
                BorderFactory.createEmptyBorder(0, 0, 0, 0)));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel franja = new JPanel(new BorderLayout(10, 0));
        franja.setBackground(color);
        franja.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        JLabel lIcono = new JLabel(icono + "  " + pc);
        lIcono.setFont(new Font("Monospaced", Font.BOLD, 22));
        lIcono.setForeground(Color.WHITE);              
        JLabel lTit = new JLabel(titulo);
        lTit.setFont(new Font("Monospaced", Font.BOLD, 14));
        lTit.setForeground(new Color(255, 255, 255, 220));
        JPanel franjaTextos = new JPanel(new GridLayout(2, 1, 0, 4));
        franjaTextos.setOpaque(false);
        franjaTextos.add(lIcono); franjaTextos.add(lTit);
        franja.add(franjaTextos, BorderLayout.CENTER);

        JPanel desc = new JPanel(new BorderLayout());
        desc.setBackground(CARD_BG);
        desc.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JTextArea txt = new JTextArea(descripcion);
        txt.setEditable(false); txt.setOpaque(false);
        txt.setFont(new Font("Monospaced", Font.PLAIN, 13));
        txt.setForeground(TXT_SEC);                     
        txt.setLineWrap(false);
        desc.add(txt, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(PANEL_BG);
        footer.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        JLabel lanzar = new JLabel("Abrir este módulo  →", JLabel.CENTER);
        lanzar.setFont(new Font("Monospaced", Font.BOLD, 13));
        lanzar.setForeground(color);                     
        footer.add(lanzar, BorderLayout.CENTER);

        card.add(franja, BorderLayout.NORTH);
        card.add(desc,   BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        card.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { accion.run(); }
            public void mouseEntered(MouseEvent e) {
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(color, 2),
                        BorderFactory.createEmptyBorder(0, 0, 0, 0)));
            }
            public void mouseExited(MouseEvent e) {
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDE, 1),
                        BorderFactory.createEmptyBorder(0, 0, 0, 0)));
            }
        });

        for (Component c : new Component[]{franja, desc, footer, txt, lanzar, lIcono, lTit}) {
            c.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) { accion.run(); }
            });
        }

        return card;
    }

    private JPanel crearPie() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(PANEL_BG);
        p.setBorder(BorderFactory.createEmptyBorder(12, 36, 12, 36));

        JLabel nota = new JLabel(
                "⚠  DEVELOPERS.  " +
                "Rodrigo Itzep, Francis Colindrez, Fabian Saravia, Edy Perez.",
                JLabel.CENTER);
        nota.setFont(new Font("Monospaced", Font.BOLD, 13));
        nota.setForeground(AMBAR);                     

        JLabel copy = new JLabel("Farmacia UMG  ·  Sistema de Gestión de Turnos  ·  v1.0",
                JLabel.CENTER);
        copy.setFont(new Font("Monospaced", Font.PLAIN, 11));
        copy.setForeground(TXT_MUTED);

        p.add(nota, BorderLayout.CENTER);
        p.add(copy, BorderLayout.SOUTH);
        return p;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) {}
            new Lanzador().setVisible(true);
        });
    }
}