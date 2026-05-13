package servidor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;


public class HiloServidor implements Runnable {

    public static final int PUERTO = 9090;

    private ServerSocket               serverSocket;
    private final GestorColas          gestor;
    private final ExecutorService      pool;
    private final List<ManejadorCliente> clientes = new ArrayList<>();
    private volatile boolean           corriendo  = false;
    private final AtomicInteger        contadorId = new AtomicInteger(1);


    private final ManejadorCliente.LogCallback logCallback;


    public HiloServidor(GestorColas gestor, ManejadorCliente.LogCallback logCallback) {
        this.gestor      = gestor;
        this.logCallback = logCallback;
        this.pool = Executors.newFixedThreadPool(10);
    }

    @Override
    public void run() {
        try {
            serverSocket = new ServerSocket(PUERTO);
            corriendo    = true;
            log("Servidor escuchando en puerto " + PUERTO);

            while (corriendo) {
                try {
                    Socket clienteSocket = serverSocket.accept();
                    int id = contadorId.getAndIncrement();
                    ManejadorCliente handler = new ManejadorCliente(
                            clienteSocket, gestor, id, logCallback);
                    synchronized (clientes) {
                        clientes.add(handler);
                        clientes.removeIf(c -> !c.isActivo());
                    }
                    pool.execute(handler);
                } catch (IOException e) {
                    if (corriendo) {
                        log("Error aceptando conexión: " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            log("No se pudo iniciar servidor en puerto " + PUERTO + ": " + e.getMessage());
        } finally {
            detener();
        }
    }


    public void detener() {
        corriendo = false;
        pool.shutdownNow();
        synchronized (clientes) {
            for (ManejadorCliente c : clientes) c.cerrar();
            clientes.clear();
        }
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            // ignorar
        }
        log("Servidor detenido.");
    }

    public boolean isCorriendo()    { return corriendo; }
    public int     getClientesActivos() {
        synchronized (clientes) {
            return (int) clientes.stream().filter(ManejadorCliente::isActivo).count();
        }
    }

    private void log(String msg) {
        if (logCallback != null) logCallback.log(msg);
        System.out.println("[HiloServidor] " + msg);
    }
}