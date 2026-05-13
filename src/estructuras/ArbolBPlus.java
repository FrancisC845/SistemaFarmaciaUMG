package estructuras;

import modelos.Usuario;
import java.util.ArrayList;
import java.util.List;

public class ArbolBPlus {

    private static final int ORDEN = 3;
    private static final int MAX_CLAVES = 2 * ORDEN - 1;
    private static final int MIN_CLAVES = ORDEN - 1;

    private Nodo raiz;
    private int  totalElementos;

    private int ultimasComparaciones;
    private int ultimosNivelesBajados;

    private static class Nodo {
        boolean  esHoja;
        List<String>  claves;
        List<Usuario> valores;
        List<Nodo>    hijos;
        Nodo          siguienteHoja;

        Nodo(boolean esHoja) {
            this.esHoja  = esHoja;
            this.claves  = new ArrayList<>();
            this.valores = new ArrayList<>();
            this.hijos   = new ArrayList<>();
        }
    }

    public ArbolBPlus() {
        raiz = new Nodo(true);
        totalElementos = 0;
    }

    public void insertar(Usuario usuario) {
        String clave = usuario.getDpi();

        Usuario existente = buscar(clave);
        if (existente != null) {
            actualizarHoja(raiz, clave, usuario);
            return;
        }

        if (raiz.claves.size() == MAX_CLAVES) {
            Nodo nuevaRaiz = new Nodo(false);
            nuevaRaiz.hijos.add(raiz);
            dividirHijo(nuevaRaiz, 0, raiz);
            raiz = nuevaRaiz;
        }

        insertarNoLleno(raiz, clave, usuario);
        totalElementos++;
    }

    private void insertarNoLleno(Nodo nodo, String clave, Usuario usuario) {
        int i = nodo.claves.size() - 1;

        if (nodo.esHoja) {
            nodo.claves.add(null);
            nodo.valores.add(null);
            while (i >= 0 && clave.compareTo(nodo.claves.get(i)) < 0) {
                nodo.claves.set(i + 1, nodo.claves.get(i));
                nodo.valores.set(i + 1, nodo.valores.get(i));
                i--;
            }
            nodo.claves.set(i + 1, clave);
            nodo.valores.set(i + 1, usuario);
        } else {
            while (i >= 0 && clave.compareTo(nodo.claves.get(i)) < 0) {
                i--;
            }
            i++;

            if (nodo.hijos.get(i).claves.size() == MAX_CLAVES) {
                dividirHijo(nodo, i, nodo.hijos.get(i));
                if (clave.compareTo(nodo.claves.get(i)) > 0) {
                    i++;
                }
            }
            insertarNoLleno(nodo.hijos.get(i), clave, usuario);
        }
    }

    private void dividirHijo(Nodo padre, int indiceHijo, Nodo hijo) {
        Nodo nuevoNodo = new Nodo(hijo.esHoja);
        String claveMediana = hijo.claves.get(ORDEN - 1);

        if (hijo.esHoja) {
            for (int j = ORDEN - 1; j < hijo.claves.size(); j++) {
                nuevoNodo.claves.add(hijo.claves.get(j));
                nuevoNodo.valores.add(hijo.valores.get(j));
            }
            nuevoNodo.siguienteHoja = hijo.siguienteHoja;
            hijo.siguienteHoja = nuevoNodo;

            while (hijo.claves.size() >= ORDEN) {
                hijo.claves.remove(hijo.claves.size() - 1);
                hijo.valores.remove(hijo.valores.size() - 1);
            }
        } else {
            for (int j = ORDEN; j < hijo.claves.size(); j++) {
                nuevoNodo.claves.add(hijo.claves.get(j));
            }
            for (int j = ORDEN; j < hijo.hijos.size(); j++) {
                nuevoNodo.hijos.add(hijo.hijos.get(j));
            }

            while (hijo.claves.size() >= ORDEN) {
                hijo.claves.remove(hijo.claves.size() - 1);
            }
            while (hijo.hijos.size() > ORDEN) {
                hijo.hijos.remove(hijo.hijos.size() - 1);
            }
        }

        padre.claves.add(indiceHijo, claveMediana);
        padre.hijos.add(indiceHijo + 1, nuevoNodo);
    }

    private void actualizarHoja(Nodo nodo, String clave, Usuario usuario) {
        if (nodo.esHoja) {
            for (int i = 0; i < nodo.claves.size(); i++) {
                if (nodo.claves.get(i).equals(clave)) {
                    nodo.valores.set(i, usuario);
                    return;
                }
            }
        } else {
            int i = 0;
            while (i < nodo.claves.size() && clave.compareTo(nodo.claves.get(i)) >= 0) {
                i++;
            }
            if (i < nodo.hijos.size()) {
                actualizarHoja(nodo.hijos.get(i), clave, usuario);
            }
        }
    }

    public Usuario buscar(String dpi) {
        ultimasComparaciones  = 0;
        ultimosNivelesBajados = 0;
        return buscarRecursivo(raiz, dpi);
    }

    private Usuario buscarRecursivo(Nodo nodo, String dpi) {
        ultimosNivelesBajados++;
        int i = 0;

        while (i < nodo.claves.size()) {
            ultimasComparaciones++;
            int cmp = dpi.compareTo(nodo.claves.get(i));
            if (cmp == 0 && nodo.esHoja) {
                return nodo.valores.get(i);
            } else if (cmp < 0) {
                break;
            }
            i++;
        }

        if (nodo.esHoja) return null;
        return buscarRecursivo(nodo.hijos.get(i), dpi);
    }

    public List<Usuario> buscarPorPrefijo(String prefijo) {
        List<Usuario> resultado = new ArrayList<>();
        Nodo hoja = encontrarPrimeraHoja(raiz, prefijo);
        if (hoja == null) return resultado;

        while (hoja != null) {
            for (int i = 0; i < hoja.claves.size(); i++) {
                if (hoja.claves.get(i).startsWith(prefijo)) {
                    resultado.add(hoja.valores.get(i));
                } else if (hoja.claves.get(i).compareTo(prefijo) > 0
                        && !hoja.claves.get(i).startsWith(prefijo)) {
                    return resultado;
                }
            }
            hoja = hoja.siguienteHoja;
        }
        return resultado;
    }

    private Nodo encontrarPrimeraHoja(Nodo nodo, String prefijo) {
        if (nodo.esHoja) return nodo;
        int i = 0;
        while (i < nodo.claves.size() && prefijo.compareTo(nodo.claves.get(i)) >= 0) {
            i++;
        }
        if (i < nodo.hijos.size()) {
            return encontrarPrimeraHoja(nodo.hijos.get(i), prefijo);
        }
        return null;
    }

    public List<Usuario> obtenerTodos() {
        List<Usuario> todos = new ArrayList<>();
        Nodo hoja = obtenerPrimeraHoja(raiz);
        while (hoja != null) {
            todos.addAll(hoja.valores);
            hoja = hoja.siguienteHoja;
        }
        return todos;
    }

    private Nodo obtenerPrimeraHoja(Nodo nodo) {
        if (nodo.esHoja) return nodo;
        return obtenerPrimeraHoja(nodo.hijos.get(0));
    }

    public int getTotalElementos()          { return totalElementos; }
    public int getUltimasComparaciones()    { return ultimasComparaciones; }
    public int getUltimosNivelesBajados()   { return ultimosNivelesBajados; }

    public int getAltura() {
        int h = 0;
        Nodo n = raiz;
        while (!n.esHoja) { h++; n = n.hijos.get(0); }
        return h;
    }

    public String reporteEficiencia(String dpi, long tiempoNs) {
        return String.format(
            "┌─ Eficiencia B+ Tree ──────────────────────┐\n" +
            "│  DPI buscado       : %-20s  │\n" +
            "│  Elementos totales : %-20d  │\n" +
            "│  Altura del árbol  : %-20d  │\n" +
            "│  Niveles recorridos: %-20d  │\n" +
            "│  Comparaciones     : %-20d  │\n" +
            "│  Tiempo de búsqueda: %-17s ns  │\n" +
            "└───────────────────────────────────────────┘",
            dpi, totalElementos, getAltura(),
            ultimosNivelesBajados, ultimasComparaciones, tiempoNs
        );
    }

    public void imprimirArbol() {
        imprimirRecursivo(raiz, 0, "RAIZ");
    }

    private void imprimirRecursivo(Nodo nodo, int nivel, String etiqueta) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < nivel; i++) sb.append("  ");
        sb.append("[").append(etiqueta).append("] ");
        sb.append(nodo.esHoja ? "HOJA" : "INTERNO");
        sb.append(" claves=").append(nodo.claves);
        System.out.println(sb);

        if (!nodo.esHoja) {
            for (int i = 0; i < nodo.hijos.size(); i++) {
                imprimirRecursivo(nodo.hijos.get(i), nivel + 1, "h" + i);
            }
        }
    }
}