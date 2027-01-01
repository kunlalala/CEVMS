package ui.participant;

import exception.CEVMSException;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import model.Event;
import model.enums.EventStatus;
import service.EventService;
import service.RegistrationService;
import service.ServiceFactory;
import ui.common.ReportTablePanel;
import ui.common.UIHelper;
import util.DateTimeUtil;

public class EventSearchPanel extends JPanel {
    private final EventService eventService;
    private final RegistrationService registrationService;
    private final JTextField keywordField;
    private final JComboBox<String> categoryBox;
    private final ReportTablePanel tablePanel;

    public EventSearchPanel() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.eventService = factory.getEventService();
        this.registrationService = factory.getRegistrationService();
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(UIHelper.BACKGROUND);
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        topPanel.setBackground(UIHelper.BACKGROUND);
        topPanel.add(new JLabel("Search:"));
        keywordField = new JTextField(18);
        keywordField.addActionListener(e -> loadEvents());
        topPanel.add(keywordField);
        topPanel.add(new JLabel("Category:"));
        categoryBox = new JComboBox<>(new String[] {
            "All Categories",
            "C001 - Workshop",
            "C002 - Career Talk",
            "C003 - Competition",
            "C004 - Exhibition",
            "C005 - Student Activity"
        });
        categoryBox.addActionListener(e -> loadEvents());
        topPanel.add(categoryBox);
        JButton searchBtn = UIHelper.createPrimaryButton("Search");
        searchBtn.addActionListener(e -> loadEvents());
        topPanel.add(searchBtn);
        JButton refreshBtn = UIHelper.createButton("Refresh");
        refreshBtn.addActionListener(e -> {
            keywordField.setText("");
            categoryBox.setSelectedIndex(0);
            loadEvents();
        });
        topPanel.add(refreshBtn);
        add(topPanel, BorderLayout.NORTH);
        String[] headers = {
            "Event ID", "Title", "Category", "Date", "Time", "Fee (RM)", "Registered / Capacity", "Registration"
        };
        tablePanel = new ReportTablePanel("Available Events", headers);
        add(tablePanel, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(UIHelper.BACKGROUND);
        JButton registerBtn = UIHelper.createPrimaryButton("Register");
        registerBtn.addActionListener(e -> registerForSelectedEvent());
        actions.add(registerBtn);
        add(actions, BorderLayout.SOUTH);
        loadEvents();
    }

    public void loadEvents() {
        try {
            String keyword = keywordField.getText().trim().toLowerCase();
            String selectedCat = selectedCategoryId();
            List<Event> approvedEvents = eventService.getEventsByStatus(EventStatus.APPROVED);
            List<String[]> rows = new ArrayList<>();
            for (Event ev : approvedEvents) {
                if (ev.getDate() != null && ev.getEndTime() != null) {
                    String dateStr = DateTimeUtil.formatDate(ev.getDate());
                    String endStr = DateTimeUtil.formatTime(ev.getEndTime());
                    if (DateTimeUtil.isPast(dateStr, endStr)) {
                        continue;
                    }
                }
                if (selectedCat != null && !selectedCat.equals(ev.getCategoryId())) {
                    continue;
                }
                if (!keyword.isEmpty()) {
                    boolean matchesId = ev.getId() != null && ev.getId().toLowerCase().contains(keyword);
                    boolean matchesTitle = ev.getTitle() != null && ev.getTitle().toLowerCase().contains(keyword);
                    boolean matchesDesc = ev.getDescription() != null && ev.getDescription().toLowerCase().contains(keyword);
                    if (!matchesId && !matchesTitle && !matchesDesc) {
                        continue;
                    }
                }
                String dateText = ev.getDate() == null ? "-" : DateTimeUtil.formatDate(ev.getDate());
                String timeText = (ev.getStartTime() == null || ev.getEndTime() == null)
                        ? "-"
                        : DateTimeUtil.formatTime(ev.getStartTime()) + " - " + DateTimeUtil.formatTime(ev.getEndTime());
                String feeText = ev.getFee() <= 0 ? "Free" : String.format("%.2f", ev.getFee());
                int registeredCount = registrationService.getRegisteredCount(ev.getId());
                String capacityText = registeredCount + " / " + ev.getCapacity();
                rows.add(new String[] {
                    ev.getId(),
                    ev.getTitle(),
                    ev.getCategoryId(),
                    dateText,
                    timeText,
                    feeText,
                    capacityText,
                    ev.getRegistrationOpen().name()
                });
            } tablePanel.setData(rows);
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void registerForSelectedEvent() {
        String eventId = tablePanel.getSelectedValue(0);
        if (eventId == null) {
            UIHelper.showWarning(this, "Please select an event from the table first.");
            return;
        }
        if (!UIHelper.confirm(this, "Register for event " + eventId + "?")) {
            return;
        }
        try {
            registrationService.registerForEvent(eventId);
            UIHelper.showInfo(this, "Successfully registered for " + eventId + ".");
            loadEvents();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private String selectedCategoryId() {
        String item = (String) categoryBox.getSelectedItem();
        if (item == null || item.startsWith("All")) {
            return null;
        } return item.split(" - ")[0].trim();
    }
}
