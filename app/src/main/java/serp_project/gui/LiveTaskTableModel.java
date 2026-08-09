package serp_project.gui;

import serp_project.model.SourceResult;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backing model for the live concurrency table — one row per item being
 * analyzed in the concurrent pass. Rows are created up front (in submission
 * order) when the dataset loads, then flip {@code QUEUED -> PROCESSING -> DONE}
 * as the engine's worker threads pick them up and finish them.
 *
 * <p><strong>Threading:</strong> this model is <em>not</em> thread-safe and is
 * only ever mutated from the Event Dispatch Thread. The engine's callbacks
 * arrive on worker/collection threads; {@code AnalysisPanel} marshals every one
 * of them onto the EDT via {@code SwingUtilities.invokeLater} before touching
 * this model. The {@code finishedOrder} column exists so the interleaving is
 * unmistakable: rows go green in completion order, not row order.
 */
final class LiveTaskTableModel extends AbstractTableModel {

    enum Status {
        QUEUED("Queued"), PROCESSING("Processing"), DONE("Done");
        final String label;
        Status(String label) { this.label = label; }
    }

    private static final String[] COLUMNS = {"Item", "Thread", "Status", "Time (ms)", "Finished #"};

    static final class Row {
        final String itemId;
        final String title;
        String thread = "—";
        Status status = Status.QUEUED;
        Long timeMs = null;
        Integer finishedOrder = null;

        Row(String itemId, String title) {
            this.itemId = itemId;
            this.title = title;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final Map<String, Integer> indexByItemId = new HashMap<>();
    private int finishedCount = 0;

    /** Replace all rows with a fresh QUEUED row per source (submission order). */
    void setItems(List<SourceResult> sources) {
        rows.clear();
        indexByItemId.clear();
        finishedCount = 0;
        for (SourceResult s : sources) {
            indexByItemId.put(s.getSource(), rows.size());
            rows.add(new Row(s.getSource(), s.getTitle()));
        }
        fireTableDataChanged();
    }

    /** Reset every existing row back to QUEUED (for a re-run on the same dataset). */
    void resetStatuses() {
        finishedCount = 0;
        for (Row r : rows) {
            r.status = Status.QUEUED;
            r.thread = "—";
            r.timeMs = null;
            r.finishedOrder = null;
        }
        fireTableDataChanged();
    }

    void markProcessing(String itemId, String thread) {
        Integer idx = indexByItemId.get(itemId);
        if (idx == null) return;
        Row r = rows.get(idx);
        r.status = Status.PROCESSING;
        r.thread = thread;
        fireTableRowsUpdated(idx, idx);
    }

    void markDone(String itemId, String thread, long elapsedMs) {
        Integer idx = indexByItemId.get(itemId);
        if (idx == null) return;
        Row r = rows.get(idx);
        r.status = Status.DONE;
        if (thread != null && !thread.isBlank()) r.thread = thread;
        r.timeMs = elapsedMs;
        r.finishedOrder = ++finishedCount;
        fireTableRowsUpdated(idx, idx);
    }

    Status statusAt(int rowIndex) {
        return rows.get(rowIndex).status;
    }

    String titleAt(int rowIndex) {
        return rows.get(rowIndex).title;
    }

    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return COLUMNS.length; }
    @Override public String getColumnName(int column) { return COLUMNS[column]; }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Row r = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> r.title;
            case 1 -> r.thread;
            case 2 -> r.status.label;
            case 3 -> r.timeMs == null ? "" : r.timeMs;
            case 4 -> r.finishedOrder == null ? "" : r.finishedOrder;
            default -> "";
        };
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }
}
