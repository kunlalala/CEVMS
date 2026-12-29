package ui.common;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.List;

/**
 * Generic table panel for lists and reports.
 * Usage:
 *   ReportTablePanel panel = new ReportTablePanel(new String[]{"ID", "Name"});
 *   panel.setData(List<String[]> rows);
 */
public class ReportTablePanel extends JPanel {

    private final DefaultTableModel model;
    private final JTable table;

    public ReportTablePanel(String... columns) {
        this(null, columns);
    }

    public ReportTablePanel(String title, String[] columns) {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(UIHelper.BACKGROUND);

        // Setup table title
        if (title != null && !title.isBlank()) {
            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
            add(titleLabel, BorderLayout.NORTH);
        }

        String[] safeColumns = columns == null ? new String[0] : columns;
        model = new DefaultTableModel(safeColumns, 0) {// column name and initial row = 0 (row will add later)
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // cannot edit directly, only edit in detailpanel
            }
        };
        table = new JTable(model);
        UIHelper.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    public void setData(List<String[]> rows) { // For RowLoader
        model.setRowCount(0);
        if (rows == null) {
            return;
        }
        for (String[] row : rows) {
            if (row != null) {
                model.addRow(row);
            }
        }
    }

    public void setRows(List<Object[]> rows) { // normally wont use this, cuz if follow DetialTablePanel RowLoader only return String array
        model.setRowCount(0);
        if (rows == null) {
            return;
        }
        for (Object[] row : rows) {
            if (row != null) {
                model.addRow(row);
            }
        }
    }

    public void addRow(Object... row) {
        model.addRow(row); // auto convert by toString() when display by JTable
    }

    public void clear() {
        model.setRowCount(0);
    }

    public JTable getTable() {
        return table;
    }

    public int getSelectedRowIndex() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    public String getSelectedValue(int column) {
        int row = getSelectedRowIndex();
        if (row < 0 || column < 0 || column >= model.getColumnCount()) {
            return null;
        }
        Object value = model.getValueAt(row, column);
        return value == null ? null : value.toString();
    }
}
