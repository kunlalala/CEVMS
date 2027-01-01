package ui.organiser;

import exception.CEVMSException;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import model.Event;
import model.VenueBooking;
import model.enums.BookingStatus;
import model.enums.RegistrationOpen;
import repository.VenueBookingRepository;
import service.EventService;
import service.RegistrationService;
import service.ServiceFactory;
import ui.common.UIHelper;
import util.DateTimeUtil;

public class RegistrationControlPanel extends JPanel {
    private final EventService eventService;
    private final RegistrationService registrationService;
    private final VenueBookingRepository venueBookingRepository;
    private final DefaultTableModel tableModel;
    private final JTable table;

    public RegistrationControlPanel() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.eventService = factory.getEventService();
        this.registrationService = factory.getRegistrationService();
        this.venueBookingRepository = factory.getVenueBookingRepository();
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        setBackground(UIHelper.BACKGROUND);
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.add(new JLabel("Manage registration status for your events:"), BorderLayout.WEST);
        JButton refreshBtn = UIHelper.createButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        topPanel.add(refreshBtn, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);
        String[] columns = {
            "Event ID", "Title", "Date", "Event Status", "Venue Booking", "Registered / Capacity", "Registration"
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
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        bottomPanel.setOpaque(false);
        JButton openBtn = UIHelper.createPrimaryButton("Open Registration");
        openBtn.addActionListener(e -> updateRegistrationState(true));
        bottomPanel.add(openBtn);
        JButton closeBtn = UIHelper.createButton("Close Registration");
        closeBtn.addActionListener(e -> updateRegistrationState(false));
        bottomPanel.add(closeBtn);
        add(bottomPanel, BorderLayout.SOUTH);
        refreshData();
    }

    public void refreshData() {
        tableModel.setRowCount(0);
        try {
            List<Event> events = eventService.getMyEvents();
            for (Event event : events) {
                String dateText = event.getDate() == null ? "-" : DateTimeUtil.formatDate(event.getDate());
                String venueText = getVenueBookingSummary(event.getId());
                int registeredCount = registrationService.getRegisteredCount(event.getId());
                String capacityText = registeredCount + " / " + event.getCapacity();
                String openText = event.getRegistrationOpen() == null
                        ? RegistrationOpen.CLOSED.name()
                        : event.getRegistrationOpen().name();
                tableModel.addRow(new Object[] {
                    event.getId(),
                    event.getTitle(),
                    dateText,
                    event.getStatus().name(),
                    venueText,
                    capacityText,
                    openText
                });
            }
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void updateRegistrationState(boolean open) {
        int row = table.getSelectedRow();
        if (row < 0) {
            UIHelper.showWarning(this, "Please select an event first.");
            return;
        }
        String eventId = String.valueOf(tableModel.getValueAt(row, 0));
        try {
            if (open) {
                eventService.setRegistrationOpen(eventId, RegistrationOpen.OPEN);
                UIHelper.showInfo(this, "Registration opened for " + eventId + ".");
            } else {
                eventService.setRegistrationOpen(eventId, RegistrationOpen.CLOSED);
                UIHelper.showInfo(this, "Registration closed for " + eventId + ".");
            }
            refreshData();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private String getVenueBookingSummary(String eventId) throws CEVMSException {
        List<VenueBooking> bookings = venueBookingRepository.findBy(b -> eventId.equals(b.getEventId()));
        for (VenueBooking booking : bookings) {
            if (booking.getStatus() == BookingStatus.CONFIRMED) {
                return "CONFIRMED (" + booking.getVenueId() + ")";
            }
        }
        return bookings.isEmpty() ? "NONE" : bookings.get(0).getStatus().name();
    }
}
