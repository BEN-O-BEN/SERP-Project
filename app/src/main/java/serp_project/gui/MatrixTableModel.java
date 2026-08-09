package serp_project.gui;

import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Backing model for the presence matrix: rows are items (sources), columns are
 * features, cells are boolean presence. The first column is the item title; the
 * rest are checkmark-shaped feature columns — the raw evidence behind the ranked
 * summary counts.
 *
 * <p>EDT-only: this model is never mutated from worker threads.
 */
final class MatrixTableModel extends AbstractTableModel {

    private List<String> itemIds = List.of();
    private List<String> itemTitles = List.of();
    private List<String> featureKeys = List.of();
    private List<String> featureLabels = List.of();
    private Map<String, Set<String>> matrix = Map.of();

    void setData(List<SourceResult> sources, List<FeatureResult> features, Map<String, Set<String>> presenceMatrix) {
        this.itemIds = sources.stream().map(SourceResult::getSource).toList();
        this.itemTitles = sources.stream().map(SourceResult::getTitle).toList();
        this.featureKeys = features.stream().map(f -> f.getFeature().toLowerCase()).toList();
        this.featureLabels = features.stream().map(FeatureResult::getFeature).toList();
        this.matrix = presenceMatrix;
        fireTableStructureChanged();
    }

    void clear() {
        itemIds = List.of();
        itemTitles = List.of();
        featureKeys = List.of();
        featureLabels = List.of();
        matrix = Map.of();
        fireTableStructureChanged();
    }

    @Override public int getRowCount() { return itemIds.size(); }
    @Override public int getColumnCount() { return 1 + featureKeys.size(); }

    @Override
    public String getColumnName(int column) {
        if (column == 0) return "Item";
        String label = featureLabels.get(column - 1);
        return label.length() > 24 ? label.substring(0, 22) + "..." : label;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        if (columnIndex == 0) {
            String title = itemTitles.get(rowIndex);
            return title.length() > 50 ? title.substring(0, 48) + "..." : title;
        }
        String itemId = itemIds.get(rowIndex);
        String featureKey = featureKeys.get(columnIndex - 1);
        Set<String> present = matrix.getOrDefault(itemId, Set.of());
        return present.contains(featureKey) ? "✓" : "";
    }

    @Override public boolean isCellEditable(int rowIndex, int columnIndex) { return false; }
}
