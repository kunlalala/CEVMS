package ui.organiser;

import exception.CEVMSException;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import model.Event;
import model.Feedback;
import service.EventService;
import service.FeedbackService;
import service.ServiceFactory;
import ui.common.UIHelper;

public class EventFeedbackPanel extends JPanel {
    private final EventService eventService;
    private final FeedbackService feedbackService;
    private final JComboBox<EventItem> eventCombo;
    private final DefaultTableModel tableModel;
    private final JLabel summaryLabel;

    public EventFeedbackPanel() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.eventService = factory.getEventService();
        this.feedbackService = factory.getFeedbackService();
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        setBackground(UIHelper.BACKGROUND);
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topPanel.setOpaque(false);
        topPanel.add(new JLabel("Event:"));
        eventCombo = new JComboBox<>();
        eventCombo.addActionListener(e -> loadFeedbackTable());
        topPanel.add(eventCombo);
        JButton refreshBtn = UIHelper.createButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        topPanel.add(refreshBtn);
        add(topPanel, BorderLayout.NORTH);

        String[] columns = { "Feedback ID", "Reg ID", "Rating", "Comment", "Submitted Date" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UIHelper.styleTable(table);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        bottomPanel.setOpaque(false);
        summaryLabel = new JLabel("Total Feedback: 0 | Average Rating: -");
        bottomPanel.add(summaryLabel);
        add(bottomPanel, BorderLayout.SOUTH);
        refreshData();
    }

    public void refreshData() {
        EventItem previous = (EventItem) eventCombo.getSelectedItem();
        String previousId = previous == null ? null : previous.event.getId();
        eventCombo.removeAllItems();
        try {
            List<Event> events = eventService.getMyEvents();
            int restoreIndex = 0;
            for (int i = 0; i < events.size(); i++) {
                Event event = events.get(i);
                eventCombo.addItem(new EventItem(event));
                if (previousId != null && previousId.equals(event.getId())) {
                    restoreIndex = i;
                }
            }
            if (eventCombo.getItemCount() > 0) {
                eventCombo.setSelectedIndex(restoreIndex);
            } else {
                tableModel.setRowCount(0);
                summaryLabel.setText("Total Feedback: 0 | Average Rating: -");
            }
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void loadFeedbackTable() {
        tableModel.setRowCount(0);
        EventItem selected = (EventItem) eventCombo.getSelectedItem();
        if (selected == null) {
            summaryLabel.setText("Total Feedback: 0 | Average Rating: -");
            return;
        }
        try {
            List<Feedback> feedbackList = feedbackService.getFeedbackForEvent(selected.event.getId());
            int totalScore = 0;
            for (Feedback fb : feedbackList) {
                totalScore += fb.getRating().getValue();
                tableModel.addRow(new Object[] {
                    fb.getId(),
                    fb.getRegistrationId(),
                    fb.getRating().toString(),
                    fb.getComment() == null ? "-" : fb.getComment(),
                    fb.getSubmittedDate()
                });
            }
            if (feedbackList.isEmpty()) {
                summaryLabel.setText("Total Feedback: 0 | Average Rating: -");
            } else {
                double avg = (double) totalScore / feedbackList.size();
                summaryLabel.setText(String.format(
                        "Total Feedback: %d | Average Rating: %.1f / 5.0",
                        feedbackList.size(), avg));
            }
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private static class EventItem {
        private final Event event;
        EventItem(Event event) {
            this.event = event;
        }

        @Override
        public String toString() {
            return event.getId() + " - " + event.getTitle();
        }
    }
}
