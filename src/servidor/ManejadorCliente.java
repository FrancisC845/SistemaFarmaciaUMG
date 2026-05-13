package servidor;
import modelos.Usuario;
import protocolo.MensajeSocket;
import java.io.*;
import java.net.Socket;
public class ManejadorCliente implements Runnable {
    private final Socket        socket;
    private final GestorColas   gestor;
    private final int           idCliente;
    private ObjectOutputStream salida;
    private ObjectInputStream  entrada;
    private volatile boolean   activo = true;
    private final LogCallback logCallback;
    @FunctionalInterface
    public interface LogCallback {
        void log(String mensaje);
    }
    public ManejadorCliente(Socket socket, GestorColas gestor,
                            int idCliente, LogCallback logCallback) {
        this.socket      = socket;
        this.gestor      = gestor;
        this.idCliente   = idCliente;
        this.logCallback = logCallback;
    }
    @Override
    public void run() {
        log("Cliente #" + idCliente + " conectado desde "
                + socket.getInetAddress().getHostAddress());
        try {
            salida = new ObjectOutputStream(socket.getOutputStream());
            salida.flush();
            entrada = new ObjectInputStream(socket.getInputStream());
            while (activo) {
                MensajeSocket msg = (MensajeSocket) entrada.readObject();
                if (msg == null) break;
                procesarMensaje(msg);
            }
        } catch (EOFException | java.net.SocketException e) {
            log("Cliente #" + idCliente + " desconectado.");
        } catch (IOException | ClassNotFoundException e) {
            log("Error cliente #" + idCliente + ": " + e.getMessage());
        } finally {
            cerrar();
        }
    }
    private void procesarMensaje(MensajeSocket msg) throws IOException {
        log("[" + msg.getOrigen() + "] → " + msg.getTipo()
                + (msg.getUsuario() != null ? " DPI=" + msg.getUsuario().getDpi() : ""));
        switch (msg.getTipo()) {
            case REGISTRO_USUARIO:
            case REGISTRO_PRIORITARIO: {
                Usuario u = msg.getUsuario();
                gestor.encolar(u);
                enviar(MensajeSocket.ack(
                        "Ticket #" + u.getTicket() + " asignado a " + u.getNombre(),
                        gestor.getTotalGeneral(),
                        gestor.getTotalPrioritaria()
                ));
                break;
            }
            case SOLICITAR_SIGUIENTE: {
                Usuario siguiente = gestor.despacharSiguiente();
                if (siguiente != null) {
                    siguiente.iniciarAtencion(msg.getOrigen().name());
                    enviar(MensajeSocket.usuarioAsignado(
                            siguiente,
                            gestor.getTotalGeneral(),
                            gestor.getTotalPrioritaria()
                    ));
                } else {
                    enviar(MensajeSocket.colaVacia());
                }
                break;
            }
            case SOLICITAR_SIGUIENTE_CAJA: {
                Usuario siguiente = gestor.despacharSiguienteCaja();
                if (siguiente != null) {
                    siguiente.iniciarAtencion("PC5");
                    enviar(MensajeSocket.usuarioAsignado(
                            siguiente,
                            gestor.getTotalGeneral(),
                            gestor.getTotalPrioritaria()
                    ));
                } else {
                    enviar(MensajeSocket.colaVacia());
                }
                break;
            }
            case FINALIZAR_ATENCION: {
                Usuario u = msg.getUsuario();
                if (msg.getOrigen() == MensajeSocket.Origen.PC3_ATENCION_A
                 || msg.getOrigen() == MensajeSocket.Origen.PC4_ATENCION_B) {
                    gestor.finalizarAtencionVentanilla(u);
                    log("Paciente " + u.getNombre() + " pasado a cola de caja.");
                    enviar(MensajeSocket.ack(
                            "Dispensación finalizada. Paciente en cola de caja: " + u.getNombre(),
                            gestor.getTotalGeneral(),
                            gestor.getTotalPrioritaria()
                    ));
                } else {
                    gestor.finalizarAtencion(u);
                    enviar(MensajeSocket.ack(
                            "Atención completa para " + u.getDpi(),
                            gestor.getTotalGeneral(),
                            gestor.getTotalPrioritaria()
                    ));
                }
                break;
            }
            case CANCELAR_USUARIO: {
                String dpi = msg.getUsuario() != null ? msg.getUsuario().getDpi() : "";
                boolean eliminadoG = gestor.getColaGeneral().eliminarPorDpi(dpi);
                boolean eliminadoP = gestor.getColaPrioritaria().eliminarPorDpi(dpi);
                boolean ok = eliminadoG || eliminadoP;
                enviar(MensajeSocket.ack(
                        ok ? "Usuario " + dpi + " cancelado." : "DPI no encontrado en cola.",
                        gestor.getTotalGeneral(),
                        gestor.getTotalPrioritaria()
                ));
                break;
            }
            case PING:
                enviar(MensajeSocket.pong());
                break;
            case DESCONEXION:
                activo = false;
                break;
            default:
                enviar(MensajeSocket.error("Tipo de mensaje no reconocido: "
                        + msg.getTipo(), MensajeSocket.Origen.PC1_SERVIDOR));
        }
    }
    public synchronized void enviar(MensajeSocket msg) throws IOException {
        if (salida != null && !socket.isClosed()) {
            salida.writeObject(msg);
            salida.flush();
            salida.reset(); 
        }
    }
    public void cerrar() {
        activo = false;
        try {
            if (!socket.isClosed()) socket.close();
        } catch (IOException e) {
        }
    }
    private void log(String msg) {
        if (logCallback != null) logCallback.log(msg);
        System.out.println("[Servidor] " + msg);
    }
    public boolean isActivo() { return activo && !socket.isClosed(); }
    public int     getId()    { return idCliente; }
}