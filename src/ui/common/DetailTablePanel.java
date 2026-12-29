package ui.common;

import exception.CEVMSException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Shared reusable table + details panel component.
 *
 * Features:
 * - table (ReportTablePanel) + optional filter combo + Refresh button (built-in)
 * - click a row -> details panel opens on the right
 * - editable fields have an Edit button; clicking it turns the value into a text field
 * - conditionally blocked fields show a dimmed Edit button; clicking it shows the reason
 * - Update button is enabled only when something has changed
 * - closing/switching rows/filtering while there are unsaved changes asks for confirmation
 * - extra action buttons can be added at the bottom of the details panel
 */
public class DetailTablePanel extends JPanel {
    //all nested interface is static

    public interface RowLoader { // all row data table need to display
        List<String[]> load(String filter) throws Exception;
    }

    public interface DetailLoader { // load detials of selected row in detail panel
        List<DetailField> load(String rowId) throws Exception;
    }

    public interface SaveHandler { // update btn action in detail panel
        void save(String rowId, Map<String, String> changedValues) throws Exception;
    }

    public interface EnableRule {
        boolean test(String rowId) throws Exception;
    }

    public interface ActionHandler {
        void execute(String rowId) throws Exception;
    }

    // Current detail panel's field (one field one data)
    private static class FieldState {
        DetailField def; 
        String value; 
        String originalValue;
        boolean editing;
        JTextField textField;
    }

    // A custom btn at the bottom of the detail panel
    private static class ActionDef {
        JButton button;
        EnableRule enabledRule;
        ActionHandler handler;
    }

    private final RowLoader rowLoader;
    private final ReportTablePanel tablePanel;
    private final JTable table;
    private final JComboBox<String> filterBox; // dropdown (for filter)
    private final String filterLabel;
    private final JPanel detailsPanel = new JPanel(new BorderLayout(8, 8));
    private final JPanel fieldsPanel = new JPanel(new GridBagLayout());
    private final JLabel detailsTitle = new JLabel("Details");
    private final JButton updateButton = UIHelper.createPrimaryButton("Update");
    private final JButton closeButton = UIHelper.createButton("Close");
    private final JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); // in the bottom of detail panel, default only have Update
    private final List<ActionDef> actions = new ArrayList<>();
    private final List<FieldState> fieldStates = new ArrayList<>();

    private DetailLoader detailLoader;
    private SaveHandler saveHandler;
    private String currentRowId;
    private String lastFilterSelection;
    private boolean suppressSelection; // True only while code (not user click) updates table selection, so the selection listener skips onRowSelectionChanged() (e.g., avoids a duplicate discard popup on cancel).
    private boolean suppressFilter;
    private int lastSelectedViewRow = -1;

    public DetailTablePanel(String title, String[] columns, RowLoader rowLoader) {
        this(title, columns, null, null, rowLoader);
    }

    public DetailTablePanel(String title, String[] columns, String[] filterOptions,
                            String filterLabel, RowLoader rowLoader) {
        this.rowLoader = rowLoader;
        this.filterLabel = filterLabel == null ? "Filter:" : filterLabel;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setBackground(UIHelper.BACKGROUND);
        
        // table
        tablePanel = new ReportTablePanel(title, columns);
        table = tablePanel.getTable();
        add(tablePanel, BorderLayout.CENTER);
        
        // filter option
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        if (filterOptions != null) {
            filterBox = new JComboBox<>(filterOptions);
            lastFilterSelection = filterOptions.length > 0 ? filterOptions[0] : null;
            south.add(new JLabel(this.filterLabel));
            south.add(filterBox);
            filterBox.addActionListener(e -> onFilterChanged());
        } else {
            filterBox = null;
        }

        // refresh btn
        JButton refreshButton = UIHelper.createButton("Refresh");
        refreshButton.addActionListener(e -> {
            if (confirmDiscardChanges()) {
                refreshData();
            }
        });
        south.add(refreshButton);
        add(south, BorderLayout.SOUTH);

        detailsPanel.setBackground(Color.WHITE);
        detailsPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 222, 230)),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        detailsPanel.setPreferredSize(new Dimension(380, 0));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        detailsTitle.setFont(UIHelper.HEADING_FONT);
        header.add(detailsTitle, BorderLayout.WEST);
        closeButton.addActionListener(e -> closeDetails());
        header.add(closeButton, BorderLayout.EAST);
        detailsPanel.add(header, BorderLayout.NORTH);

        fieldsPanel.setBackground(Color.WHITE);
        JScrollPane fieldScroll = new JScrollPane(fieldsPanel);
        fieldScroll.setBorder(BorderFactory.createEmptyBorder());
        fieldScroll.getViewport().setBackground(Color.WHITE);
        detailsPanel.add(fieldScroll, BorderLayout.CENTER);

        actionsPanel.setBackground(Color.WHITE);
        updateButton.setEnabled(false);
        updateButton.addActionListener(e -> saveChanges());
        actionsPanel.add(updateButton);
        detailsPanel.add(actionsPanel, BorderLayout.SOUTH);

        add(detailsPanel, BorderLayout.EAST);
        detailsPanel.setVisible(false);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || suppressSelection) { // getValueIsAdjusting true when mouse 1 is holding, false when release the finger
                return;
            }
            onRowSelectionChanged();
        });
    }

    public void setDetailLoader(DetailLoader detailLoader) {
        this.detailLoader = detailLoader;
    }

    public void setSaveHandler(SaveHandler saveHandler) {
        this.saveHandler = saveHandler;
    }

    /**
     * Adds an custom action button at the bottom of the details panel (after Update).
     * ========================================
     * example
     * ========================================
     * panel.addDetailAction(
        "Delete",                                // btn label
        rowId -> userService.canDelete(rowId),   // return true or false (decide whether can delete or not)
        rowId -> {                               // what to do after clicked
            userService.delete(rowId);
            panel.refreshData();                 
        });

        bottom of the detail panel will looks like -> [Update] [Delete]
     */
    public void addDetailAction(String label, EnableRule enabledRule, ActionHandler handler) {
        JButton button = UIHelper.createButton(label);
        ActionDef def = new ActionDef();
        def.button = button;
        def.enabledRule = enabledRule;
        def.handler = handler;
        button.addActionListener(e -> runAction(def));
        actions.add(def);
        actionsPanel.add(button);
        updateActionButtons();
    }

    public void refreshData() {
        String filter = filterBox == null ? null : (String) filterBox.getSelectedItem();
        String keep = currentRowId;
        try {
            List<String[]> rows = rowLoader.load(filter);
            suppressSelection = true; // Safety only, safe to delete: setData() wipes all rows, so the selected row becomes -1. The listener still fires, but onRowSelectionChanged() returns early when the row is < 0.
            tablePanel.setData(rows);
            suppressSelection = false;
            if (keep != null) { // set the selected row to the row before we press refresh, and also the details panel (when we alr selected a row)
                int viewRow = findViewRowById(keep); // find in refreshed table
                if (viewRow >= 0) { // if found
                    suppressSelection = true; // set true so it wont trigger onRowSelectionChanged(); 
                    table.setRowSelectionInterval(viewRow, viewRow); // set selected row
                    suppressSelection = false;
                    lastSelectedViewRow = viewRow;
                    loadDetailsForSelectedRow();
                    return;
                }
            }
            showEmptyDetails(); 
        } catch (Exception ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    public String getSelectedRowId() {
        return currentRowId;
    }

    public String getDetailValue(String key) {
        for (FieldState state : fieldStates) {
            if (state.def.getKey().equals(key)) {
                return state.value;
            }
        }
        return null;
    }

    // Find the view row index by row ID (column 0), since a row's position may change after refresh.
    // Returns -1 if not found.
    private int findViewRowById(String rowId) {
        for (int viewRow = 0; viewRow < table.getRowCount(); viewRow++) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            Object value = table.getModel().getValueAt(modelRow, 0);
            if (value != null && rowId.equals(value.toString())) {
                return viewRow;
            }
        }
        return -1;
    }

    private void onFilterChanged() {
        if (suppressFilter || filterBox == null) {
            return;
        }
        String selected = (String) filterBox.getSelectedItem(); // convert to string cuz getSelectedItem return Object
        if (Objects.equals(selected, lastFilterSelection)) {
            return;
        }
        if (!confirmDiscardChanges()) {
            suppressFilter = true; // Safety only: revert without re-triggering (equals check already blocks it)
            filterBox.setSelectedItem(lastFilterSelection);
            suppressFilter = false;
            return;
        }
        lastFilterSelection = selected;
        refreshData();
    }

    private void onRowSelectionChanged() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        if (hasChanges() && currentRowId != null) {
            if (!UIHelper.confirm(this, "You have unsaved changes. Discard them?")) { // if user choose no
                suppressSelection = true;
                if (lastSelectedViewRow >= 0 && lastSelectedViewRow < table.getRowCount()) {
                    table.setRowSelectionInterval(lastSelectedViewRow, lastSelectedViewRow);
                }
                suppressSelection = false;
                return;
            }
        }
        lastSelectedViewRow = viewRow;
        loadDetailsForSelectedRow();
    }

    // Load the selected row's details: get DetailFields(ui.common) from detailLoader(define using setter),
    // wrap each in a FieldState (tracks original vs. edited value), then show the panel.
    private void loadDetailsForSelectedRow() {
        String rowId = tablePanel.getSelectedValue(0);
        if (rowId == null || rowId.isBlank()) {
            showEmptyDetails();
            return;
        }
        currentRowId = rowId;
        lastSelectedViewRow = table.getSelectedRow();
        detailsTitle.setText("Details - " + rowId);
        fieldStates.clear();
        if (detailLoader != null) {
            try {
                List<DetailField> fields = detailLoader.load(rowId);
                if (fields != null) {
                    for (DetailField field : fields) {
                        FieldState state = new FieldState();
                        state.def = field;
                        state.value = field.getValue();
                        state.originalValue = field.getValue();
                        fieldStates.add(state);
                    }
                }
            } catch (Exception ex) {
                UIHelper.showError(this, ex.getMessage());
            }
        }
        detailsPanel.setVisible(true);
        renderFields();
        updateActionButtons();
    }

    private void showEmptyDetails() {
        currentRowId = null;
        fieldStates.clear();
        fieldsPanel.removeAll();
        fieldsPanel.revalidate();
        fieldsPanel.repaint();
        updateUpdateButton();
        updateActionButtons();
        detailsPanel.setVisible(false);
    }

    private void renderFields() {
        fieldsPanel.removeAll();
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;
        for (FieldState state : fieldStates) {
            gbc.gridy = row++;
            gbc.gridx = 0;
            gbc.weightx = 0;
            JLabel label = new JLabel(state.def.getLabel() + ":");
            label.setFont(UIHelper.NORMAL_FONT);
            fieldsPanel.add(label, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1;
            if (state.editing) {
                JTextField textField = new JTextField(state.value);
                state.textField = textField;
                textField.getDocument().addDocumentListener(new DocumentListener() {
                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        onFieldTextChanged(state, textField);
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        onFieldTextChanged(state, textField);
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                        onFieldTextChanged(state, textField);
                    }
                });
                fieldsPanel.add(textField, gbc);
                SwingUtilities.invokeLater(textField::requestFocusInWindow);
            } else {
                state.textField = null;
                JLabel valueLabel = new JLabel(state.value.isEmpty() ? "-" : state.value);
                valueLabel.setFont(UIHelper.NORMAL_FONT);
                fieldsPanel.add(valueLabel, gbc);
            }

            gbc.gridx = 2;
            gbc.weightx = 0;
            if (state.def.isEditable() || state.def.getBlockedReason() != null) {
                JButton editButton = UIHelper.createButton("Edit");
                editButton.setMargin(new Insets(1, 6, 1, 6));
                if (!state.def.isEditable()) {
                    editButton.setForeground(Color.GRAY);
                    editButton.setToolTipText(state.def.getBlockedReason());
                }
                if (state.editing) {
                    editButton.setEnabled(false);
                }
                editButton.addActionListener(e -> startEdit(state));
                fieldsPanel.add(editButton, gbc);
            }
        }
        fieldsPanel.revalidate();
        fieldsPanel.repaint();
        updateUpdateButton();
    }

    private void onFieldTextChanged(FieldState state, JTextField textField) {
        state.value = textField.getText();
        updateUpdateButton();
    }

    private void startEdit(FieldState state) {
        if (!state.def.isEditable()) {
            if (state.def.getBlockedReason() != null) {
                UIHelper.showWarning(this, state.def.getLabel() + " cannot be edited: "
                        + state.def.getBlockedReason());
            }
            return;
        }
        state.editing = true;
        renderFields();
    }

    private boolean hasChanges() {
        for (FieldState state : fieldStates) {
            if (!Objects.equals(state.value, state.originalValue)) {
                return true;
            }
        }
        return false;
    }

    private void updateUpdateButton() {
        updateButton.setEnabled(currentRowId != null && saveHandler != null && hasChanges());
    }

    private void saveChanges() {
        if (currentRowId == null || saveHandler == null || !hasChanges()) {
            return;
        }
        Map<String, String> changed = new LinkedHashMap<>();
        for (FieldState state : fieldStates) {
            if (!Objects.equals(state.value, state.originalValue)) {
                changed.put(state.def.getKey(), state.value);
            }
        }
        try {
            saveHandler.save(currentRowId, changed);
            UIHelper.showInfo(this, "Changes saved.");
            refreshData();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        } catch (Exception ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private boolean confirmDiscardChanges() {
        if (!hasChanges()) {
            return true;
        }
        return UIHelper.confirm(this, "You have unsaved changes. Discard them?");
    }

    private void closeDetails() {
        if (!confirmDiscardChanges()) {
            return;
        }
        suppressSelection = true;
        table.clearSelection();
        suppressSelection = false;
        lastSelectedViewRow = -1;
        showEmptyDetails();
    }

    // Enable each action button only if a row is selected and its rule allows it
    private void updateActionButtons() {
        for (ActionDef def : actions) {
            boolean enabled = currentRowId != null;
            if (enabled && def.enabledRule != null) {
                try {
                    enabled = def.enabledRule.test(currentRowId);
                } catch (Exception ex) {
                    enabled = false;
                }
            }
            def.button.setEnabled(enabled);
        }
    }

    private void runAction(ActionDef def) {
        if (currentRowId == null) {
            return;
        }
        if (hasChanges()) {
            // when user choose no
            if (!UIHelper.confirm(this, "You have unsaved changes. Continue without saving them?")) {
                return;
            }
        }
        try {
            def.handler.execute(currentRowId);
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        } catch (Exception ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }
}
