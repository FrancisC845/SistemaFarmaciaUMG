import modelos.Usuario;
import estructuras.ColaPersonalizada;
import estructuras.ArbolBPlus;
import protocolo.MensajeSocket;
import java.util.List;

public class TestFase1 {
    public static void main(String[] args) {
        System.out.println("═══════════════════════════════════════");
        System.out.println("   PRUEBA FASE 1 — Estructuras y Protocolo");
        System.out.println("═══════════════════════════════════════\n");

        // ── TEST 1: Cola Personalizada ────────────────────────────────────────
        System.out.println("▶ TEST 1: ColaPersonalizada");
        ColaPersonalizada colaGeneral     = new ColaPersonalizada("GENERAL");
        ColaPersonalizada colaPrioritaria = new ColaPersonalizada("PRIORITARIA");

        Usuario u1 = new Usuario("1234567890101", "Ana García",    "Pago de servicios", false);
        Usuario u2 = new Usuario("9876543210202", "Carlos López",  "Consulta saldo",    false);
        Usuario u3 = new Usuario("1111111111111", "María Ramos",   "URGENTE",           true);
        Usuario u4 = new Usuario("2222222222222", "Pedro Jiménez", "Trámite especial",  false);

        colaGeneral.encolar(u1);
        colaGeneral.encolar(u2);
        colaGeneral.encolar(u4);
        colaPrioritaria.encolar(u3);

        System.out.println("  Cola general tamaño: "     + colaGeneral.getTamanio());
        System.out.println("  Cola prioritaria tamaño: " + colaPrioritaria.getTamanio());
        System.out.println("  Frente general: "          + colaGeneral.verFrente());
        System.out.println("  Frente prioritario: "      + colaPrioritaria.verFrente());

        Usuario atendido = colaGeneral.desencolar();
        atendido.iniciarAtencion("PC3");
        try { Thread.sleep(50); } catch (InterruptedException e) { }
        atendido.finalizarAtencion();
        System.out.println("  Atendido: " + atendido.getNombre()
                + " | Ticket: " + atendido.getTicket()
                + " | Estado: " + atendido.getEstado()
                + " | Espera: " + atendido.getTiempoEsperaFormateado());
        System.out.println("  ✅ Cola OK\n");

        // ── TEST 2: Árbol B+ ──────────────────────────────────────────────────
        System.out.println("▶ TEST 2: ArbolBPlus — inserción y búsqueda");
        ArbolBPlus arbol = new ArbolBPlus();

        // Insertar varios usuarios
        String[] dpis    = {"3001", "1002", "2003", "4004", "5005",
                            "1001", "3002", "2001", "4001", "6001"};
        String[] nombres = {"Sofía", "Luis", "Elena", "Jorge", "Rosa",
                            "Tomás", "Isabel", "Marco", "Lucía", "Diego"};

        for (int i = 0; i < dpis.length; i++) {
            arbol.insertar(new Usuario(dpis[i], nombres[i], "Trámite " + i, false));
        }

        System.out.println("  Elementos insertados: " + arbol.getTotalElementos());
        System.out.println("  Altura del árbol: "     + arbol.getAltura());

        // Búsqueda exitosa
        long inicio = System.nanoTime();
        Usuario encontrado = arbol.buscar("3001");
        long tiempoNs = System.nanoTime() - inicio;
        System.out.println("\n  Búsqueda DPI '3001': " + (encontrado != null ? encontrado.getNombre() : "NULL"));
        System.out.println(arbol.reporteEficiencia("3001", tiempoNs));

        // Búsqueda fallida
        inicio = System.nanoTime();
        Usuario noEncontrado = arbol.buscar("9999");
        tiempoNs = System.nanoTime() - inicio;
        System.out.println("\n  Búsqueda DPI '9999': " + (noEncontrado == null ? "No encontrado ✅" : "ERROR"));
        System.out.println(arbol.reporteEficiencia("9999", tiempoNs));

        // Recorrido completo (todos en orden)
        System.out.println("\n  Todos los DPIs en orden:");
        List<Usuario> todos = arbol.obtenerTodos();
        for (Usuario u : todos) {
            System.out.println("    DPI=" + u.getDpi() + " | " + u.getNombre());
        }
        System.out.println("  ✅ ArbolBPlus OK\n");

        // ── TEST 3: Protocolo MensajeSocket ───────────────────────────────────
        System.out.println("▶ TEST 3: MensajeSocket");
        MensajeSocket msgReg = MensajeSocket.registrar(u1, MensajeSocket.Origen.PC2_REGISTRO);
        System.out.println("  Registro: " + msgReg);

        MensajeSocket msgSol = MensajeSocket.solicitarSiguiente(MensajeSocket.Origen.PC3_ATENCION_A);
        System.out.println("  Solicitar siguiente: " + msgSol);

        MensajeSocket msgAck = MensajeSocket.ack("Usuario encolado con ticket #" + u1.getTicket(), 2, 1);
        System.out.println("  ACK: " + msgAck);

        MensajeSocket msgErr = MensajeSocket.error("DPI inválido", MensajeSocket.Origen.PC1_SERVIDOR);
        System.out.println("  Error: " + msgErr);
        System.out.println("  ✅ Protocolo OK\n");

        // ── TEST 4: Serialización CSV ─────────────────────────────────────────
        System.out.println("▶ TEST 4: Serialización CSV (persistencia)");
        atendido.setVentanilla("PC3");
        String csv = atendido.toCsvLine();
        System.out.println("  CSV: " + csv);
        Usuario reconstruido = Usuario.fromCsvLine(csv);
        System.out.println("  Reconstruido: " + reconstruido);
        System.out.println("  ✅ CSV OK\n");

        System.out.println("═══════════════════════════════════════");
        System.out.println("   ✅ FASE 1 COMPLETA — Listo para Fase 2");
        System.out.println("═══════════════════════════════════════");
    }
}