package ui.organiser;

import exception.CEVMSException;
import model.Event;
import model.enums.EventStatus;
import service.EventService;
import service.ServiceFactory;
import ui.common.UIHelper;
import util.DateTimeUtil;
import util.Validator;
import javax.swing.*;
import java.awt.*;

public class ProposalFormPanel extends JPanel{
    private final EventService eventService = ServiceFactory.getInstance().getEventService();
    private final JComboBox<Object> draftSelector = new JComboBox<>();
    private final JTextField titleField = new JTextField(28);
    private final JTextArea descriptionArea = new JTextArea(3, 28);
    private final JComboBox<String> categoryBox = new JComboBox<>(new String[]{
        "C001 - Workshop", 
        "C002 - Career Talk",
        "C003 - Competition", 
        "C004 - Exhibition",
        "C005 - Student Activity"
    });
    private final JTextField dataField = new JTextField(14);
    private final JTextField startField = new JTextField(8);
    private final JTextField endField = new JTextField(8);
    private final JTextField feeField = new JTextField(10);
    private final JTextField capacityField = new JTextField(10);
    private final JButton saveDraftBtn = UIHelper.createButton("Save as Draft");
    private final JButton submitBtn = UIHelper.createPrimaryButton("Submit for Approval");
    private final JButton updateDraftBtn = UIHelper.createPrimaryButton("Update Draft");
    private String editingEventId = null;

    public ProposalFormPanel() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setBackground(UIHelper.BACKGROUND);
        JPanel form = new JPanel(new GridBagLayout());
        UIHelper.styleCard(form);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        int row = 0;
        addRow(form, gbc, row++, "Edit Existing Draft", draftSelector);
        addRow(form, gbc, row++, "Title", titleField);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        addRow(form, gbc, row++, "Description", new JScrollPane(descriptionArea));
        addRow(form, gbc, row++, "Category", categoryBox);
        addRow(form, gbc, row++, "Date (yyyy-MM-dd)", dataField );
        addRow(form, gbc, row++, "Start Time (HH:mm)", startField);
        addRow(form, gbc, row++, "End Time (HH:mm)", endField);
        addRow(form, gbc, row++, "Fee (RM)", feeField);
        addRow(form, gbc, row++, "Capacity", capacityField);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setBackground(Color.WHITE);
        JButton clearBtn = UIHelper.createButton("New / Clear");
        buttons.add(saveDraftBtn);
        buttons.add(submitBtn);
        buttons.add(updateDraftBtn);
        buttons.add(clearBtn);
        gbc.gridx = 1;
        gbc.gridy = row;
        form.add(buttons, gbc);
        add(form, BorderLayout.NORTH);
        draftSelector.addActionListener(e -> onDraftSelected());
        saveDraftBtn.addActionListener(e -> saveNew(false));
        submitBtn.addActionListener(e -> saveNew(true));
        updateDraftBtn.addActionListener(e -> saveUpdatedDraft());
        clearBtn.addActionListener(e -> resetForm());
        loadDrafts();
        resetForm();
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        form.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        form.add(field, gbc);
    }

    public void loadDrafts() {
        draftSelector.removeAllItems();
        draftSelector.addItem("-- New Proposal --");
        try {
            for (Event ev : eventService.getMyEvents()) {
                if (ev.getStatus() == EventStatus.DRAFT) {
                    draftSelector.addItem(ev);
                }
            }
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void onDraftSelected() {
        Object selected = draftSelector.getSelectedItem();
        if (!(selected instanceof Event ev)) {
            editingEventId = null;
            updateButtonStates();
            return;
        }
        editingEventId = ev.getId();
        titleField.setText(ev.getTitle());
        descriptionArea.setText(ev.getDescription());
        selectCategoryById(ev.getCategoryId());
        dataField.setText(DateTimeUtil.formatDate(ev.getDate()));
        startField.setText(DateTimeUtil.formatTime(ev.getStartTime()));
        endField.setText(DateTimeUtil.formatTime(ev.getEndTime()));
        feeField.setText(String.format("%.2f", ev.getFee()));
        capacityField.setText(String.valueOf(ev.getCapacity()));
        updateButtonStates();
    }

    private void selectCategoryById(String categoryId) {
        if (categoryId == null) {
            return; 
        }
        for (int i = 0; i < categoryBox.getItemCount(); i++) {
            if (categoryBox.getItemAt(i).startsWith(categoryId)) {
                categoryBox.setSelectedIndex(i);
                return;
            }
        }
    }

    private String selectedCategoryId() {
        String item = (String) categoryBox.getSelectedItem();
        return item == null ? "": item.split(" - ")[0].trim();
    }

    private void saveNew(boolean submit) {
        try {
            double fee = Validator.parseAmount(feeField.getText(), "Fee");
            int capacity = Validator.parseInt(capacityField.getText(), "Capacity", 1, 100000);
            Event created = eventService.createProposal(titleField.getText(), descriptionArea.getText(), selectedCategoryId(), 
            dataField.getText(), startField.getText(), endField.getText(), fee, capacity, null, submit);
            UIHelper.showInfo(this, "Proposal " + created.getId() + (submit ? " submitted." : " saved as draft."));
            loadDrafts();
            resetForm(); 
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void saveUpdatedDraft() {
        if (editingEventId == null) {
            return; 
        }
        try {
            double fee = Validator.parseAmount(feeField.getText(), "Fee");
            int capacity = Validator.parseInt(capacityField.getText(), "Capacity", 1, 100000);
            eventService.updateDraft(editingEventId, titleField.getText(), descriptionArea.getText(), selectedCategoryId(), 
            dataField.getText(), startField.getText(), endField.getText(), fee, capacity);
            UIHelper.showInfo(this, "Draft " + editingEventId + " updated.");
            loadDrafts();
            resetForm();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void resetForm() {
        editingEventId = null; 
        if (draftSelector.getItemCount() > 0) {
            draftSelector.setSelectedIndex(0);
        }
        titleField.setText("");
        descriptionArea.setText("");
        categoryBox.setSelectedIndex(0);
        dataField.setText("");
        startField.setText("");
        endField.setText("");
        feeField.setText("0.00");
        capacityField.setText("");
        updateButtonStates();
    }

    private void updateButtonStates() {
        boolean editing = editingEventId != null;
        saveDraftBtn.setEnabled(!editing);
        submitBtn.setEnabled(!editing);
        updateDraftBtn.setEnabled(editing);
    }
}