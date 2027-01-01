package ui.organiser;

import exception.CEVMSException;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import model.AttendanceRecord;
import model.Event;
import model.Registration;
import model.User;
import model.enums.AttendanceStatus;
import model.enums.RegistrationStatus;
import repository.RegistrationRepository;
import repository.UserRepository;
import service.AttendanceService;
import service.EventService;
import service.ServiceFactory;
import ui.common.UIHelper;
import util.DateTimeUtil;

public class AttendancePanel extends JPanel {

    private final EventService eventService;
    private final AttendanceService attendanceService;
    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;

    private final JComboBox<EventItem> eventCombo;
    private final DefaultTableModel tableModel;
    private final JTable table;

    public AttendancePanel() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.eventService = factory.getEventService();
        this.attendanceService = factory.getAttendanceService();
        // Used temporarily until RegistrationService is implemented.
        this.registrationRepository = factory.getRegistrationRepository();
        this.userRepository = factory.getUserRepository();

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        setBackground(UIHelper.BACKGROUND);

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topPanel.setOpaque(false);
        topPanel.add(new JLabel("Event:"));

        eventCombo = new JComboBox<>();
        eventCombo.addActionListener(e -> loadAttendanceTable());
        topPanel.add(eventCombo);

        JButton refreshBtn = UIHelper.createButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        topPanel.add(refreshBtn);

        add(topPanel, BorderLayout.NORTH);

        String[] columns = {
            "Reg ID", "Participant ID", "Participant Name", "Reg Date", "Attendance", "Recorded Date"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UIHelper.styleTable(table);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Bottom bar: mark attendance actions
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        bottomPanel.setOpaque(false);

        JButton presentBtn = UIHelper.createPrimaryButton("Mark PRESENT");
        presentBtn.addActionListener(e -> markSelected(AttendanceStatus.PRESENT));
        bottomPanel.add(presentBtn);

        JButton absentBtn = UIHelper.createButton("Mark ABSENT");
        absentBtn.addActionListener(e -> markSelected(AttendanceStatus.ABSENT));
        bottomPanel.add(absentBtn);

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
            }
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void loadAttendanceTable() {
        tableModel.setRowCount(0);
        EventItem selected = (EventItem) eventCombo.getSelectedItem();
        if (selected == null) {
            return;
        }

        try {
            String eventId = selected.event.getId();
            List<Registration> registrations = registrationRepository.findByEventId(eventId);
            List<AttendanceRecord> records = attendanceService.getAttendanceForEvent(eventId);

            Map<String, AttendanceRecord> recordByRegId = new HashMap<>();
            for (AttendanceRecord record : records) {
                recordByRegId.put(record.getRegistrationId(), record);
            }

            for (Registration reg : registrations) {
                if (reg.getStatus() != RegistrationStatus.REGISTERED) {
                    continue;
                }
                User participant = userRepository.findById(reg.getParticipantId());
                String name = participant != null ? participant.getName() : reg.getParticipantId();
                String regDate = reg.getRegDate() == null ? "-" : DateTimeUtil.formatDate(reg.getRegDate());

                AttendanceRecord record = recordByRegId.get(reg.getId());
                String statusText = record == null ? "NOT RECORDED" : record.getStatus().name();
                String recordedDate = record == null ? "-" : record.getRecordedDate();

                tableModel.addRow(new Object[] {
                    reg.getId(), reg.getParticipantId(), name, regDate, statusText, recordedDate
                });
            }
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void markSelected(AttendanceStatus status) {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIHelper.showWarning(this, "Please select a registration first.");
            return;
        }

        String regId = String.valueOf(tableModel.getValueAt(row, 0));
        try {
            attendanceService.recordAttendance(regId, status);
            UIHelper.showInfo(this, "Attendance updated to " + status.name() + " for " + regId + ".");
            loadAttendanceTable();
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
