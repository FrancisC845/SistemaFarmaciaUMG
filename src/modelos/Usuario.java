package modelos;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Usuario implements Serializable {

    private static final long serialVersionUID = 1L;

    private String dpi;
    private String nombre;
    private int    ticket;
    private String motivo;

    private long   tiempoRegistro;
    private long   tiempoInicioAtencion;
    private long   tiempoFinAtencion;
    private long   tiempoEsperaMs;
    private long   tiempoAtencionMs;

    private EstadoUsuario estado;
    private boolean        esPrioritario;
    private String        ventanilla;

    private String fechaRegistro;

    public enum EstadoUsuario {
        EN_ESPERA,
        SIENDO_ATENDIDO,
        ATENDIDO,
        CANCELADO
    }

    public Usuario() {}

    public Usuario(String dpi, String nombre, String motivo, boolean esPrioritario) {
        this.dpi           = dpi;
        this.nombre        = nombre;
        this.motivo        = motivo;
        this.esPrioritario = esPrioritario;
        this.estado        = EstadoUsuario.EN_ESPERA;
        this.tiempoRegistro = System.currentTimeMillis();
        this.fechaRegistro  = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public void iniciarAtencion(String ventanilla) {
        this.tiempoInicioAtencion = System.currentTimeMillis();
        this.tiempoEsperaMs       = tiempoInicioAtencion - tiempoRegistro;
        this.estado               = EstadoUsuario.SIENDO_ATENDIDO;
        this.ventanilla           = ventanilla;
    }

    public void finalizarAtencion() {
        this.tiempoFinAtencion = System.currentTimeMillis();
        this.tiempoAtencionMs  = tiempoFinAtencion - tiempoInicioAtencion;
        this.estado            = EstadoUsuario.ATENDIDO;
    }

    public String getTiempoEsperaFormateado() {
        return formatearMs(tiempoEsperaMs);
    }

    public String getTiempoAtencionFormateado() {
        return formatearMs(tiempoAtencionMs);
    }

    private String formatearMs(long ms) {
        if (ms <= 0) return "00:00";
        long seg  = ms / 1000;
        long min  = seg / 60;
        long segs = seg % 60;
        return String.format("%02d:%02d", min, segs);
    }

    public String toCsvLine() {
        return String.join("|",
                dpi,
                String.valueOf(ticket),
                nombre,
                motivo,
                String.valueOf(esPrioritario),
                ventanilla != null ? ventanilla : "N/A",
                estado.name(),
                fechaRegistro,
                String.valueOf(tiempoEsperaMs),
                String.valueOf(tiempoAtencionMs)
        );
    }

    public static Usuario fromCsvLine(String linea) {
        if (linea == null || linea.isBlank()) return null;
        String[] p = linea.split("\\|", -1);
        if (p.length < 10) return null;
        try {
            Usuario u = new Usuario();
            u.dpi    = p[0].trim();
            u.nombre = p[2].trim();
            u.motivo = p[3].trim();

            try { u.ticket = Integer.parseInt(p[1].trim()); }
            catch (NumberFormatException e) { u.ticket = 0; }

            String prio = p[4].trim().toLowerCase();
            u.esPrioritario = prio.equals("true") || prio.equals("1");

            u.ventanilla = p[5].trim();

            try {
                u.estado = EstadoUsuario.valueOf(p[6].trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                u.estado = EstadoUsuario.ATENDIDO;
            }

            u.fechaRegistro = p[7].trim();

            try { u.tiempoEsperaMs   = Long.parseLong(p[8].trim()); }
            catch (NumberFormatException e) { u.tiempoEsperaMs = 0; }

            try { u.tiempoAtencionMs = Long.parseLong(p[9].trim()); }
            catch (NumberFormatException e) { u.tiempoAtencionMs = 0; }

            return u;
        } catch (Exception e) {
            System.err.println("[Usuario] Línea ignorada: " + linea);
            return null;
        }
    }

    @Override
    public String toString() {
        return String.format("Usuario{dpi='%s', ticket=%d, nombre='%s', estado=%s, prioritario=%s}",
                dpi, ticket, nombre, estado, esPrioritario);
    }

    public String getDpi()                         { return dpi; }
    public void   setDpi(String dpi)               { this.dpi = dpi; }

    public String getNombre()                      { return nombre; }
    public void   setNombre(String nombre)         { this.nombre = nombre; }

    public int    getTicket()                      { return ticket; }
    public void   setTicket(int ticket)            { this.ticket = ticket; }

    public String getMotivo()                      { return motivo; }
    public void   setMotivo(String motivo)         { this.motivo = motivo; }

    public EstadoUsuario getEstado()               { return estado; }
    public void          setEstado(EstadoUsuario e){ this.estado = e; }

    public boolean isEsPrioritario()               { return esPrioritario; }
    public void    setEsPrioritario(boolean p)     { this.esPrioritario = p; }

    public String getVentanilla()                  { return ventanilla; }
    public void   setVentanilla(String v)          { this.ventanilla = v; }

    public long   getTiempoRegistro()              { return tiempoRegistro; }
    public void   setTiempoRegistro(long t)        { this.tiempoRegistro = t; }

    public long   getTiempoEsperaMs()              { return tiempoEsperaMs; }
    public long   getTiempoAtencionMs()            { return tiempoAtencionMs; }

    public String getFechaRegistro()               { return fechaRegistro; }
    public void   setFechaRegistro(String f)       { this.fechaRegistro = f; }
}