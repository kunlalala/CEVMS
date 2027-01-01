package ui.organiser;

import exception.CEVMSException;
import model.Event;
import service.EventService;
import service.ServiceFactory;
import ui.common.ReportTablePanel;
import ui.common.UIHelper;
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class MyEventsPanel extends JPanel {
    private final EventService eventService = ServiceFactory.getInstance().getEventService();
    private final ReportTablePanel tablePanel;
    
    public MyEventsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(UIHelper.BACKGROUND);
        tablePanel = new ReportTablePanel("My Events", new String[]{"ID", "Title", "Date", "Start Time", "End Time", "Fee (RM)", "Status", "Capacity", "Registration", "Remarks"});
        add(tablePanel, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(UIHelper.BACKGROUND);
        JButton refreshBtn = UIHelper.createButton("Refresh");
        JButton submitBtn = UIHelper.createButton("Submit");
        JButton cancelBtn = UIHelper.createButton("Cancel");
        refreshBtn.addActionListener(e -> loadEvents());
        submitBtn.addActionListener(e -> submitSelectedDraft());
        cancelBtn.addActionListener(e -> cancelSelectedEvent());
        actions.add(refreshBtn);
        actions.add(submitBtn);
        actions.add(cancelBtn);
        add(actions, BorderLayout.SOUTH);
        loadEvents();
    }

    public void loadEvents() {
        try {
            List<Event> events = eventService.getMyEvents();
            List<String[]> rows = new ArrayList<>();
            for (Event ev : events) {
                rows.add(new String[]{
                        ev.getId(),
                        ev.getTitle(),
                        ev.getDate().toString(),
                        ev.getStartTime().toString(),
                        ev.getEndTime().toString(),
                        String.format("%.2f", ev.getFee()),
                        ev.getStatus().name(),
                        String.valueOf(ev.getCapacity()),
                        ev.getRegistrationOpen().name(),
                        ev.getRemarks() == null ? "" : ev.getRemarks()});
            }
            tablePanel.setData(rows);
        } catch (CEVMSException ex) {
                UIHelper.showError(this, ex.getMessage());
            }
    }

    private void submitSelectedDraft() {
        String eventId = getSelectedEventId();
        if (eventId == null) {
            return;
        }
        if (!UIHelper.confirm(this, "Submit draft " + eventId + " for manager approval?")) {
            return;
        }
        try {
            eventService.submitDraft(eventId);
            UIHelper.showInfo(this, "Event " + eventId + " submitted");
            loadEvents(); 
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void cancelSelectedEvent() {
        String eventId = getSelectedEventId();
        if (eventId == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this, "Enter cancellation reason for" + eventId + ":");
        if (reason == null) {
            return;
        }
        try {
            eventService.cancelEvent(eventId, reason);
            UIHelper.showInfo(this, "Event " + eventId + " cancelled.");
            loadEvents(); } catch (CEVMSException ex) {
                UIHelper.showError(this, ex.getMessage());
        }
    }

    private String getSelectedEventId() {
        String id = tablePanel.getSelectedValue(0);
        if (id == null) {
            UIHelper.showWarning(this, "Please select an event from the table first.");
        }
        return id;
    }
    
}
