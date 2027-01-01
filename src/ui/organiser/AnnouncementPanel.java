package ui.organiser;

import exception.CEVMSException;
import model.Announcement;
import model.Event;
import service.AnnouncementService;
import service.EventService;
import service.ServiceFactory;
import ui.common.ReportTablePanel;
import ui.common.UIHelper;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

public class AnnouncementPanel extends JPanel {
    private final EventService eventService = ServiceFactory.getInstance().getEventService();
    private final AnnouncementService announcementService = ServiceFactory.getInstance().getAnnouncementService();
    private final JComboBox<Event> eventSelector = new JComboBox<>();
    private final JTextField titleField = new JTextField(28);
    private final JTextArea messageArea = new JTextArea(3, 28);
    private final ReportTablePanel tablePanel;

    public AnnouncementPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(UIHelper.BACKGROUND);
        JPanel form = new JPanel(new GridBagLayout());
        UIHelper.styleCard(form);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        int row = 0;
        addRow(form, gbc, row++, "Event", eventSelector);
        addRow(form, gbc, row++, "Title", titleField);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        addRow(form, gbc, row++, "Message", new JScrollPane(messageArea));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setBackground(Color.WHITE);
        JButton publishBtn = UIHelper.createPrimaryButton("Publish Announcement");
        JButton refreshBtn = UIHelper.createButton("Refresh");
        buttons.add(publishBtn);
        buttons.add(refreshBtn);
        gbc.gridx = 1;
        gbc.gridy = row;
        form.add(buttons, gbc);
        add(form, BorderLayout.NORTH);
        tablePanel = new ReportTablePanel("Event Announcements", new String[] {
            "ID", "Title", "Message", "Posted Date"
        });
        add(tablePanel, BorderLayout.CENTER);
        eventSelector.addActionListener(e -> loadAnnouncements());
        publishBtn.addActionListener(e -> publish());
        refreshBtn.addActionListener(e -> loadEvents());
        loadEvents(); 
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        form.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        form.add(field, gbc);
    }

    public void loadEvents() {
        eventSelector.removeAllItems();
        try {
            for (Event ev : eventService.getMyEvents()) {
                eventSelector.addItem(ev);
            }
            loadAnnouncements();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    public void loadAnnouncements() {
        Event selected = (Event) eventSelector.getSelectedItem();
        if (selected == null) {
            tablePanel.clear();
            return;
        }
        try {
            List<Announcement> list = announcementService.getAnnouncementsForEvent(selected.getId());
            List<String[]> rows = new ArrayList<>();
            for (Announcement a : list) {
                rows.add(new String[] {
                    a.getId(),
                    a.getTitle(),
                    a.getMessage(),
                    a.getPostedDate()
                });
            }

            tablePanel.setData(rows);
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void publish() {
        Event selected = (Event) eventSelector.getSelectedItem();
        if (selected == null) {
            UIHelper.showWarning(this, "Please select an event first");
            return; 
        } try {
            Announcement created = announcementService.publishAnnouncement(
                selected.getId(),
                titleField.getText(),
                messageArea.getText());
                UIHelper.showInfo(this, "Announcement " + created.getId() + " published.");
                titleField.setText("");
                messageArea.setText("");
                loadAnnouncements();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }
}
