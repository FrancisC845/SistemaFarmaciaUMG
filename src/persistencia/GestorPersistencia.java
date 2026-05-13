package persistencia;

import estructuras.ArbolBPlus;
import modelos.Usuario;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class GestorPersistencia {

    private static final String ARCHIVO_DATOS   = "farmacia_atenciones.txt";
    private static final String ARCHIVO_REPORTE = "reporte_diario.txt";
    private static final DateTimeFormatter FMT  =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ArbolBPlus        arbol;
    private final ReentrantLock    lock = new ReentrantLock();

    private int    totalCargados      = 0;
    private int    totalDuplicados    = 0;
    private long   tiempoCargaMs      = 0;

    public GestorPersistencia(ArbolBPlus arbol) {
        this.arbol = arbol;
    }

    public String cargarDesdeArchivo() {
        lock.lock();
        long inicio = System.currentTimeMillis();
        StringBuilder reporte = new StringBuilder();

        File f = new File(ARCHIVO_DATOS);
        if (!f.exists()) {
            return "⚠ Archivo no encontrado: " + ARCHIVO_DATOS
                    + "\nSe creará al finalizar la primera atención.";
        }

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String linea;
            int lineaNum = 0;
            int errores  = 0;

            while ((linea = br.readLine()) != null) {
                lineaNum++;
                if (linea.isBlank()) continue;
                try {
                    Usuario u = Usuario.fromCsvLine(linea);
                    if (u != null) {
                        if (arbol.buscar(u.getDpi()) != null) {
                            totalDuplicados++;
                        }
                        arbol.insertar(u);
                        totalCargados++;
                    }
                } catch (Exception e) {
                    errores++;
                    reporte.append("  ⚠ Error en línea ").append(lineaNum)
                           .append(": ").append(e.getMessage()).append("\n");
                }
            }

            tiempoCargaMs = System.currentTimeMillis() - inicio;

            reporte.insert(0,
                "╔══════════════════════════════════════╗\n" +
                "║   CARGA DE HISTORIAL — FARMACIA      ║\n" +
                "╠══════════════════════════════════════╣\n" +
                "║  Archivo : " + padR(ARCHIVO_DATOS, 26) + "║\n" +
                "║  Cargados: " + padR(String.valueOf(totalCargados), 26) + "║\n" +
                "║  Duplicad: " + padR(String.valueOf(totalDuplicados), 26) + "║\n" +
                "║  Errores : " + padR(String.valueOf(errores), 26) + "║\n" +
                "║  Tiempo  : " + padR(tiempoCargaMs + " ms", 26) + "║\n" +
                "║  Altura B+: " + padR(String.valueOf(arbol.getAltura()), 25) + "║\n" +
                "╚══════════════════════════════════════╝\n"
            );

        } catch (IOException e) {
            reporte.append("Error crítico leyendo archivo: ").append(e.getMessage());
        } finally {
            lock.unlock();
        }
        return reporte.toString();
    }

    public void guardarAtencion(Usuario u) {
        lock.lock();
        try (PrintWriter pw = new PrintWriter(new FileWriter(ARCHIVO_DATOS, true))) {
            pw.println(u.toCsvLine());
            arbol.insertar(u);
        } catch (IOException e) {
            System.err.println("[Persistencia] Error guardando: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    public ResultadoBusqueda buscarConMetricas(String dpi) {
        long inicio = System.nanoTime();
        Usuario u   = arbol.buscar(dpi);
        long durNs  = System.nanoTime() - inicio;

        return new ResultadoBusqueda(
                u,
                arbol.getUltimasComparaciones(),
                arbol.getUltimosNivelesBajados(),
                durNs,
                arbol.getTotalElementos(),
                arbol.getAltura()
        );
    }

    public List<Usuario> buscarPorPrefijo(String prefijo) {
        return arbol.buscarPorPrefijo(prefijo);
    }

    public List<Usuario> obtenerTodos() {
        return arbol.obtenerTodos();
    }

    public String generarReporteDiario() {
        lock.lock();
        try {
            List<Usuario> todos = arbol.obtenerTodos();
            String hoy = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

            List<Usuario> atencionesHoy = new ArrayList<>();
            for (Usuario u : todos) {
                if (u.getFechaRegistro() != null
                        && u.getFechaRegistro().startsWith(hoy)
                        && u.getEstado() == Usuario.EstadoUsuario.ATENDIDO) {
                    atencionesHoy.add(u);
                }
            }

            int    totalAtendidos   = atencionesHoy.size();
            int    prioritarios     = 0;
            long   sumaEspera       = 0;
            long   sumaAtencion     = 0;
            Map<String, Integer> porVentanilla = new LinkedHashMap<>();
            Map<String, Integer> porMotivo     = new LinkedHashMap<>();

            for (Usuario u : atencionesHoy) {
                if (u.isEsPrioritario()) prioritarios++;
                sumaEspera   += u.getTiempoEsperaMs();
                sumaAtencion += u.getTiempoAtencionMs();

                String v = u.getVentanilla() != null ? u.getVentanilla() : "N/A";
                porVentanilla.merge(v, 1, Integer::sum);

                String motivo = clasificarMotivo(u.getMotivo());
                porMotivo.merge(motivo, 1, Integer::sum);
            }

            long promedioEspera   = totalAtendidos > 0 ? sumaEspera   / totalAtendidos : 0;
            long promedioAtencion = totalAtendidos > 0 ? sumaAtencion / totalAtendidos : 0;

            StringBuilder sb = new StringBuilder();
            sb.append("╔══════════════════════════════════════════╗\n");
            sb.append("║     FARMACIA UMG                         ║\n");
            sb.append("║     REPORTE DIARIO — ").append(hoy).append("      ║\n");
            sb.append("╠══════════════════════════════════════════╣\n");
            sb.append("║  Total atendidos : ").append(padR(String.valueOf(totalAtendidos), 22)).append("║\n");
            sb.append("║  Prioritarios    : ").append(padR(String.valueOf(prioritarios), 22)).append("║\n");
            sb.append("║  Generales       : ").append(padR(String.valueOf(totalAtendidos - prioritarios), 22)).append("║\n");
            sb.append("║  Espera promedio : ").append(padR(formatMs(promedioEspera), 22)).append("║\n");
            sb.append("║  Atención prom.  : ").append(padR(formatMs(promedioAtencion), 22)).append("║\n");
            sb.append("╠══════════════════════════════════════════╣\n");
            sb.append("║  Por ventanilla:                         ║\n");
            for (Map.Entry<String, Integer> e : porVentanilla.entrySet()) {
                sb.append("║     ").append(padR(e.getKey() + ": " + e.getValue(), 38)).append("║\n");
            }
            sb.append("╠══════════════════════════════════════════╣\n");
            sb.append("║  Por tipo de servicio:                   ║\n");
            for (Map.Entry<String, Integer> e : porMotivo.entrySet()) {
                sb.append("║     ").append(padR(e.getKey() + ": " + e.getValue(), 38)).append("║\n");
            }
            sb.append("╚══════════════════════════════════════════╝\n");

            String contenido = sb.toString();
            try (PrintWriter pw = new PrintWriter(new FileWriter(ARCHIVO_REPORTE, false))) {
                pw.println(contenido);
            } catch (IOException e) {
                sb.append("\n⚠ No se pudo guardar el archivo de reporte.");
            }

            return contenido;

        } finally {
            lock.unlock();
        }
    }

    private String clasificarMotivo(String motivo) {
        if (motivo == null) return "Otro";
        String m = motivo.toLowerCase();
        if (m.contains("venta") || m.contains("medicamento") || m.contains("receta"))
            return "Dispensación";
        if (m.contains("consulta") || m.contains("precio") || m.contains("informacion"))
            return "Consulta";
        if (m.contains("devolucion") || m.contains("cambio"))
            return "Devolución";
        if (m.contains("caja") || m.contains("pago"))
            return "Caja";
        return "Otro";
    }

    private String formatMs(long ms) {
        if (ms <= 0) return "00:00";
        long s = ms / 1000;
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    private String padR(String s, int len) {
        if (s.length() >= len) return s.substring(0, len);
        return s + " ".repeat(len - s.length());
    }

    public int  getTotalCargados()   { return totalCargados; }
    public int  getTotalDuplicados() { return totalDuplicados; }
    public long getTiempoCargaMs()   { return tiempoCargaMs; }

    public static class ResultadoBusqueda {
        public final Usuario usuario;
        public final int      comparaciones;
        public final int      niveles;
        public final long     tiempoNs;
        public final int      totalEnArbol;
        public final int      alturaArbol;
        public final boolean encontrado;

        public ResultadoBusqueda(Usuario u, int comp, int niv,
                                  long ns, int total, int altura) {
            this.usuario      = u;
            this.comparaciones = comp;
            this.niveles      = niv;
            this.tiempoNs     = ns;
            this.totalEnArbol = total;
            this.alturaArbol  = altura;
            this.encontrado   = (u != null);
        }

        public String formatoDetalle() {
            StringBuilder sb = new StringBuilder();
            if (encontrado) {
                sb.append("✅ PACIENTE ENCONTRADO\n");
                sb.append("─────────────────────────\n");
                sb.append("DPI        : ").append(usuario.getDpi()).append("\n");
                sb.append("Nombre     : ").append(usuario.getNombre()).append("\n");
                sb.append("Ticket     : #").append(usuario.getTicket()).append("\n");
                sb.append("Servicio   : ").append(usuario.getMotivo()).append("\n");
                sb.append("Ventanilla : ").append(usuario.getVentanilla()).append("\n");
                sb.append("Fecha      : ").append(usuario.getFechaRegistro()).append("\n");
                sb.append("T.Espera   : ").append(usuario.getTiempoEsperaFormateado()).append("\n");
                sb.append("T.Atención : ").append(usuario.getTiempoAtencionFormateado()).append("\n");
                sb.append("Prioritario: ").append(usuario.isEsPrioritario() ? "Sí ⭐" : "No").append("\n");
            } else {
                sb.append("❌ PACIENTE NO ENCONTRADO\n");
                sb.append("─────────────────────────\n");
            }
            sb.append("\n┌─ Eficiencia Árbol B+ ──────────┐\n");
            sb.append("│ Total registros : ").append(padLeft(String.valueOf(totalEnArbol), 13)).append(" │\n");
            sb.append("│ Altura árbol    : ").append(padLeft(String.valueOf(alturaArbol), 13)).append(" │\n");
            sb.append("│ Niveles bajados : ").append(padLeft(String.valueOf(niveles), 13)).append(" │\n");
            sb.append("│ Comparaciones   : ").append(padLeft(String.valueOf(comparaciones), 13)).append(" │\n");
            sb.append("│ Tiempo búsqueda : ").append(padLeft(tiempoNs + " ns", 13)).append(" │\n");
            sb.append("└────────────────────────────────┘\n");
            return sb.toString();
        }

        private String padLeft(String s, int len) {
            if (s.length() >= len) return s;
            return " ".repeat(len - s.length()) + s;
        }
    }
}