package servidor;
import estructuras.ColaPersonalizada;
import estructuras.ArbolBPlus;
import modelos.Usuario;
import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
public class GestorColas {
    private final ColaPersonalizada colaGeneral;
    private final ColaPersonalizada colaPrioritaria;
    private final ColaPersonalizada colaCaja;   
    private final ArbolBPlus arbol;
    private final String     archivoPlano;
    private final ReentrantLock archivoLock = new ReentrantLock();
    private final List<Runnable> observadores = new ArrayList<>();
    private final ReentrantLock obsLock       = new ReentrantLock();
    public GestorColas(String rutaArchivo) {
        this.colaGeneral     = new ColaPersonalizada("GENERAL");
        this.colaPrioritaria = new ColaPersonalizada("PRIORITARIA");
        this.colaCaja        = new ColaPersonalizada("CAJA");
        this.arbol           = new ArbolBPlus();
        this.archivoPlano    = rutaArchivo;
        cargarDesdeArchivo(); 
    }
    public void encolar(Usuario usuario) {
        if (usuario.isEsPrioritario()) {
            colaPrioritaria.encolar(usuario);
        } else {
            colaGeneral.encolar(usuario);
        }
        notificarObservadores();
    }
    public Usuario despacharSiguiente() {
        Usuario u = null;
        if (!colaPrioritaria.estaVacia()) {
            u = colaPrioritaria.desencolar();
        } else if (!colaGeneral.estaVacia()) {
            u = colaGeneral.desencolar();
        }
        if (u != null) notificarObservadores();
        return u;
    }
    public void finalizarAtencionVentanilla(Usuario usuario) {
        usuario.finalizarAtencion();                       
        usuario.setEstado(modelos.Usuario.EstadoUsuario.EN_ESPERA); 
        colaCaja.encolar(usuario);
        notificarObservadores();
        System.out.println("[GestorColas] Pasado a cola caja: " + usuario.getNombre());
    }
    public void finalizarAtencion(Usuario usuario) {
        usuario.finalizarAtencion();
        arbol.insertar(usuario);
        guardarEnArchivo(usuario);
        notificarObservadores();
    }
    public Usuario despacharSiguienteCaja() {
        Usuario u = colaCaja.desencolar();
        if (u != null) notificarObservadores();
        return u;
    }
    public Usuario buscarPorDpi(String dpi) {
        return arbol.buscar(dpi);
    }
    public String reporteEficiencia(String dpi, long tiempoNs) {
        return arbol.reporteEficiencia(dpi, tiempoNs);
    }
    public List<Usuario> obtenerTodosAtendidos() {
        return arbol.obtenerTodos();
    }
    private void guardarEnArchivo(Usuario u) {
        archivoLock.lock();
        try (PrintWriter pw = new PrintWriter(
                new FileWriter(archivoPlano, true))) {
            pw.println(u.toCsvLine());
        } catch (IOException e) {
            System.err.println("[GestorColas] Error escribiendo archivo: " + e.getMessage());
        } finally {
            archivoLock.unlock();
        }
    }
    private void cargarDesdeArchivo() {
        File f = new File(archivoPlano);
        if (!f.exists()) return;
        archivoLock.lock();
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String linea;
            int cargados = 0;
            while ((linea = br.readLine()) != null) {
                if (linea.isBlank()) continue;
                Usuario u = Usuario.fromCsvLine(linea);
                if (u != null) {
                    arbol.insertar(u);
                    cargados++;
                }
            }
            System.out.println("[GestorColas] Cargados " + cargados
                    + " registros desde " + archivoPlano);
        } catch (IOException e) {
            System.err.println("[GestorColas] Error leyendo archivo: " + e.getMessage());
        } finally {
            archivoLock.unlock();
        }
    }
    public void agregarObservador(Runnable r) {
        obsLock.lock();
        try { observadores.add(r); }
        finally { obsLock.unlock(); }
    }
    private void notificarObservadores() {
        obsLock.lock();
        try {
            for (Runnable r : observadores) r.run();
        } finally {
            obsLock.unlock();
        }
    }
    public ColaPersonalizada getColaGeneral()      { return colaGeneral; }
    public ColaPersonalizada getColaPrioritaria()  { return colaPrioritaria; }
    public ColaPersonalizada getColaCaja()         { return colaCaja; }
    public ArbolBPlus        getArbol()            { return arbol; }
    public int               getTotalGeneral()     { return colaGeneral.getTamanio(); }
    public int               getTotalPrioritaria() { return colaPrioritaria.getTamanio(); }
    public int               getTotalCaja()        { return colaCaja.getTamanio(); }
}