package protocolo;
import modelos.Usuario;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
public class MensajeSocket implements Serializable {
    private static final long serialVersionUID = 2L;
    public enum TipoMensaje {
        REGISTRO_USUARIO,           
        REGISTRO_PRIORITARIO,       
        SOLICITAR_SIGUIENTE,        
        SOLICITAR_SIGUIENTE_CAJA,   
        INICIAR_ATENCION,           
        FINALIZAR_ATENCION,         
        CANCELAR_USUARIO,           
        USUARIO_ASIGNADO,           
        ACK_REGISTRO,               
        COLA_VACIA,                 
        ERROR,                      
        ACTUALIZAR_TABLA,           
        PING,                       
        PONG,                       
        DESCONEXION                 
    }
    public enum Origen {
        PC1_SERVIDOR,
        PC2_REGISTRO,
        PC3_ATENCION_A,
        PC4_ATENCION_B,
        PC5_VENTAS
    }
    private TipoMensaje  tipo;
    private Origen       origen;
    private Usuario      usuario;        
    private String       mensaje;        
    private int          totalEnCola;    
    private int          totalPrioritaria; 
    private String       timestamp;      
    private boolean      exitoso;        
    public MensajeSocket() {
        this.timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        this.exitoso = true;
    }
    public static MensajeSocket registrar(Usuario u, Origen origen) {
        MensajeSocket m = new MensajeSocket();
        m.tipo    = u.isEsPrioritario() ? TipoMensaje.REGISTRO_PRIORITARIO
                                        : TipoMensaje.REGISTRO_USUARIO;
        m.origen  = origen;
        m.usuario = u;
        return m;
    }
    public static MensajeSocket solicitarSiguiente(Origen ventanilla) {
        MensajeSocket m = new MensajeSocket();
        m.tipo   = TipoMensaje.SOLICITAR_SIGUIENTE;
        m.origen = ventanilla;
        return m;
    }
    public static MensajeSocket solicitarSiguienteCaja() {
        MensajeSocket m = new MensajeSocket();
        m.tipo   = TipoMensaje.SOLICITAR_SIGUIENTE_CAJA;
        m.origen = Origen.PC5_VENTAS;
        return m;
    }
    public static MensajeSocket usuarioAsignado(Usuario u, int qGeneral, int qPrioritaria) {
        MensajeSocket m = new MensajeSocket();
        m.tipo              = TipoMensaje.USUARIO_ASIGNADO;
        m.origen            = Origen.PC1_SERVIDOR;
        m.usuario           = u;
        m.totalEnCola       = qGeneral;
        m.totalPrioritaria  = qPrioritaria;
        m.exitoso           = true;
        return m;
    }
    public static MensajeSocket colaVacia() {
        MensajeSocket m = new MensajeSocket();
        m.tipo    = TipoMensaje.COLA_VACIA;
        m.origen  = Origen.PC1_SERVIDOR;
        m.exitoso = false;
        return m;
    }
    public static MensajeSocket iniciarAtencion(Usuario u, Origen ventanilla) {
        MensajeSocket m = new MensajeSocket();
        m.tipo    = TipoMensaje.INICIAR_ATENCION;
        m.origen  = ventanilla;
        m.usuario = u;
        return m;
    }
    public static MensajeSocket finalizarAtencion(Usuario u, Origen ventanilla) {
        MensajeSocket m = new MensajeSocket();
        m.tipo    = TipoMensaje.FINALIZAR_ATENCION;
        m.origen  = ventanilla;
        m.usuario = u;
        m.exitoso = true;
        return m;
    }
    public static MensajeSocket error(String descripcion, Origen origen) {
        MensajeSocket m = new MensajeSocket();
        m.tipo    = TipoMensaje.ERROR;
        m.origen  = origen;
        m.mensaje = descripcion;
        m.exitoso = false;
        return m;
    }
    public static MensajeSocket ack(String info, int qGeneral, int qPrioritaria) {
        MensajeSocket m = new MensajeSocket();
        m.tipo             = TipoMensaje.ACK_REGISTRO;
        m.origen           = Origen.PC1_SERVIDOR;
        m.mensaje          = info;
        m.totalEnCola      = qGeneral;
        m.totalPrioritaria = qPrioritaria;
        m.exitoso          = true;
        return m;
    }
    public static MensajeSocket actualizarTabla(int qGeneral, int qPrioritaria) {
        MensajeSocket m = new MensajeSocket();
        m.tipo             = TipoMensaje.ACTUALIZAR_TABLA;
        m.origen           = Origen.PC1_SERVIDOR;
        m.totalEnCola      = qGeneral;
        m.totalPrioritaria = qPrioritaria;
        return m;
    }
    public static MensajeSocket ping(Origen origen) {
        MensajeSocket m = new MensajeSocket();
        m.tipo   = TipoMensaje.PING;
        m.origen = origen;
        return m;
    }
    public static MensajeSocket pong() {
        MensajeSocket m = new MensajeSocket();
        m.tipo   = TipoMensaje.PONG;
        m.origen = Origen.PC1_SERVIDOR;
        return m;
    }
    public TipoMensaje getTipo()                          { return tipo; }
    public void        setTipo(TipoMensaje tipo)          { this.tipo = tipo; }
    public Origen      getOrigen()                        { return origen; }
    public void        setOrigen(Origen origen)           { this.origen = origen; }
    public Usuario     getUsuario()                       { return usuario; }
    public void        setUsuario(Usuario usuario)        { this.usuario = usuario; }
    public String      getMensaje()                       { return mensaje; }
    public void        setMensaje(String mensaje)         { this.mensaje = mensaje; }
    public int         getTotalEnCola()                   { return totalEnCola; }
    public void        setTotalEnCola(int total)          { this.totalEnCola = total; }
    public int         getTotalPrioritaria()              { return totalPrioritaria; }
    public void        setTotalPrioritaria(int total)     { this.totalPrioritaria = total; }
    public String      getTimestamp()                     { return timestamp; }
    public boolean     isExitoso()                        { return exitoso; }
    public void        setExitoso(boolean exitoso)        { this.exitoso = exitoso; }
    @Override
    public String toString() {
        return String.format("MensajeSocket{tipo=%s, origen=%s, usuario=%s, exitoso=%s, ts=%s}",
                tipo, origen,
                usuario != null ? usuario.getDpi() : "null",
                exitoso, timestamp);
    }
}