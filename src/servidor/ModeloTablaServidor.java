package servidor;
import modelos.Usuario;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
public class ModeloTablaServidor extends AbstractTableModel {
    private static final String[] COLUMNAS = {
        "Ticket", "DPI", "Nombre", "Motivo", "Tipo Cola", "Estado", "Registro"
    };
    private final List<Usuario> filas = new ArrayList<>();
    public void actualizar(Usuario[] general, Usuario[] prioritaria, Usuario[] caja) {
        filas.clear();
        for (Usuario u : prioritaria) filas.add(u);  
        for (Usuario u : general)    filas.add(u);   
        for (Usuario u : caja)       filas.add(u);   
        fireTableDataChanged();
    }
    @Override
    public int getRowCount()    { return filas.size(); }
    @Override
    public int getColumnCount() { return COLUMNAS.length; }
    @Override
    public String getColumnName(int col) { return COLUMNAS[col]; }
    @Override
    public Object getValueAt(int row, int col) {
        if (row >= filas.size()) return "";
        Usuario u = filas.get(row);
        switch (col) {
            case 0: return u.getTicket();
            case 1: return u.getDpi();
            case 2: return u.getNombre();
            case 3: return u.getMotivo();
            case 4:
                if (u.getVentanilla() != null
                        && (u.getVentanilla().equals("PC3") || u.getVentanilla().equals("PC4"))) {
                    return "💰 EN CAJA";
                }
                return u.isEsPrioritario() ? "⭐ PRIORITARIA" : "GENERAL";
            case 5: return u.getEstado().name();
            case 6: return u.getFechaRegistro();
            default: return "";
        }
    }
    @Override
    public Class<?> getColumnClass(int col) {
        if (col == 0) return Integer.class;
        return String.class;
    }
    @Override
    public boolean isCellEditable(int row, int col) { return false; }
    public Usuario getUsuarioEnFila(int row) {
        if (row >= 0 && row < filas.size()) return filas.get(row);
        return null;
    }
}