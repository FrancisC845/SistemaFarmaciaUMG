package estructuras;

import modelos.Usuario;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.Condition;

public class ColaPersonalizada {

    private static class Nodo {
        Usuario  dato;
        Nodo     siguiente;
        Nodo     anterior;

        Nodo(Usuario dato) {
            this.dato = dato;
        }
    }

    private Nodo            cabeza;
    private Nodo            cola;
    private int             tamanio;
    private final String    nombre;

    private final ReentrantLock lock      = new ReentrantLock(true);
    private final Condition     noVacia   = lock.newCondition();

    private static int contadorTickets = 1;
    private static final ReentrantLock ticketLock = new ReentrantLock();

    public ColaPersonalizada(String nombre) {
        this.nombre  = nombre;
        this.tamanio = 0;
    }

    public void encolar(Usuario usuario) {
        lock.lock();
        try {
            ticketLock.lock();
            try {
                usuario.setTicket(contadorTickets++);
            } finally {
                ticketLock.unlock();
            }

            Nodo nuevo = new Nodo(usuario);
            if (cola == null) {
                cabeza = nuevo;
                cola   = nuevo;
            } else {
                nuevo.anterior = cola;
                cola.siguiente = nuevo;
                cola           = nuevo;
            }
            tamanio++;
            noVacia.signalAll();
        } finally {
            lock.unlock();
        }
    }

    public Usuario desencolar() {
        lock.lock();
        try {
            if (cabeza == null) return null;

            Usuario dato = cabeza.dato;
            cabeza = cabeza.siguiente;
            if (cabeza != null) {
                cabeza.anterior = null;
            } else {
                cola = null;
            }
            tamanio--;
            return dato;
        } finally {
            lock.unlock();
        }
    }

    public Usuario desencolarBloqueante() throws InterruptedException {
        lock.lock();
        try {
            while (cabeza == null) {
                noVacia.await();
            }
            return desencolar();
        } finally {
            lock.unlock();
        }
    }

    public Usuario verFrente() {
        lock.lock();
        try {
            return (cabeza != null) ? cabeza.dato : null;
        } finally {
            lock.unlock();
        }
    }

    public boolean eliminarPorDpi(String dpi) {
        lock.lock();
        try {
            Nodo actual = cabeza;
            while (actual != null) {
                if (actual.dato.getDpi().equals(dpi)) {
                    if (actual.anterior != null) actual.anterior.siguiente = actual.siguiente;
                    else cabeza = actual.siguiente;

                    if (actual.siguiente != null) actual.siguiente.anterior = actual.anterior;
                    else cola = actual.anterior;

                    tamanio--;
                    return true;
                }
                actual = actual.siguiente;
            }
            return false;
        } finally {
            lock.unlock();
        }
    }

    public Usuario[] toArray() {
        lock.lock();
        try {
            Usuario[] arr = new Usuario[tamanio];
            Nodo actual = cabeza;
            int i = 0;
            while (actual != null) {
                arr[i++] = actual.dato;
                actual = actual.siguiente;
            }
            return arr;
        } finally {
            lock.unlock();
        }
    }

    public boolean estaVacia()   {
        lock.lock(); try { return tamanio == 0; } finally { lock.unlock(); }
    }

    public int getTamanio()      {
        lock.lock(); try { return tamanio; } finally { lock.unlock(); }
    }

    public String getNombre()    { return nombre; }

    public static void resetContador() {
        ticketLock.lock();
        try { contadorTickets = 1; } finally { ticketLock.unlock(); }
    }

    @Override
    public String toString() {
        return String.format("Cola[%s | tamaño=%d | siguiente=%s]",
                nombre, tamanio,
                cabeza != null ? cabeza.dato.toString() : "vacía");
    }
}