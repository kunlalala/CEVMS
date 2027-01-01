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
import model.Event;
import model.Venue;
import model.VenueBooking;
import model.enums.EventStatus;
import model.enums.VenueStatus;
import service.EventService;
import service.ServiceFactory;
import service.VenueService;
import ui.common.UIHelper;
import util.DateTimeUtil;

public class VenueRequestPanel extends JPanel {
    private final EventService eventService;
    private final VenueService venueService;
    private final JComboBox<EventItem> eventCombo;
    private final JComboBox<VenueItem> venueCombo;
    private final DefaultTableModel tableModel;

    public VenueRequestPanel() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.eventService = factory.getEventService();
        this.venueService = factory.getVenueService();
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        setBackground(UIHelper.BACKGROUND);
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topPanel.setOpaque(false);
        topPanel.add(new JLabel("Event:"));
        eventCombo = new JComboBox<>();
        topPanel.add(eventCombo);
        topPanel.add(new JLabel("Venue:"));
        venueCombo = new JComboBox<>();
        topPanel.add(venueCombo);
        JButton requestBtn = UIHelper.createPrimaryButton("Request Venue");
        requestBtn.addActionListener(e -> submitBookingRequest());
        topPanel.add(requestBtn);
        JButton refreshBtn = UIHelper.createButton("Refresh");
        refreshBtn.addActionListener(e -> refreshData());
        topPanel.add(refreshBtn);
        add(topPanel, BorderLayout.NORTH);
        String[] columns = { "Booking ID", "Event", "Venue", "Date", "Time", "Status", "Remarks" };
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
        refreshData();
    }

    public void refreshData() {
        eventCombo.removeAllItems();
        venueCombo.removeAllItems();
        tableModel.setRowCount(0);

        try {
            List<Event> events = eventService.getMyEvents();
            Map<String, Event> eventById = new HashMap<>();
            for (Event event : events) {
                eventById.put(event.getId(), event);
                if (event.getStatus() == EventStatus.APPROVED) {
                    eventCombo.addItem(new EventItem(event));
                }
            }
            List<Venue> venues = venueService.getAllVenues();
            Map<String, Venue> venueById = new HashMap<>();
            for (Venue venue : venues) {
                venueById.put(venue.getId(), venue);
                if (venue.getStatus() == VenueStatus.ACTIVE) {
                    venueCombo.addItem(new VenueItem(venue));
                }
            }
            List<VenueBooking> bookings = venueService.getAllBookings();
            for (VenueBooking booking : bookings) {
                Event event = eventById.get(booking.getEventId());
                if (event == null) {
                    continue;
                }
                Venue venue = venueById.get(booking.getVenueId());
                String venueLabel = venue != null
                        ? venue.getId() + " - " + venue.getName()
                        : booking.getVenueId();
                String dateText = event.getDate() == null ? "-" : DateTimeUtil.formatDate(event.getDate());
                String timeText = (event.getStartTime() == null || event.getEndTime() == null)
                        ? "-"
                        : DateTimeUtil.formatTime(event.getStartTime()) + " - " + DateTimeUtil.formatTime(event.getEndTime());
                String remarks = booking.getRemarks() == null ? "-" : booking.getRemarks();
                tableModel.addRow(new Object[] {
                    booking.getId(),
                    event.getId() + " - " + event.getTitle(),
                    venueLabel,
                    dateText,
                    timeText,
                    booking.getStatus().name(),
                    remarks
                });
            }
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void submitBookingRequest() {
        EventItem selectedEvent = (EventItem) eventCombo.getSelectedItem();
        VenueItem selectedVenue = (VenueItem) venueCombo.getSelectedItem();
        if (selectedEvent == null) {
            UIHelper.showWarning(this, "No APPROVED event selected.");
            return;
        }
        if (selectedVenue == null) {
            UIHelper.showWarning(this, "No ACTIVE venue selected.");
            return;
        }

        try {
            venueService.requestBooking(selectedEvent.event.getId(), selectedVenue.venue.getId());
            UIHelper.showInfo(this, "Venue request submitted for " + selectedEvent.event.getId() + ".");
            refreshData();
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

    private static class VenueItem {
        private final Venue venue;
        VenueItem(Venue venue) {
            this.venue = venue;
        }

        @Override
        public String toString() {
            return venue.getId() + " - " + venue.getName() + " (Cap: " + venue.getCapacity() + ")";
        }
    }
}
