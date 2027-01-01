package ui.participant;

import exception.CEVMSException;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import model.Announcement;
import model.Event;
import model.Payment;
import model.Registration;
import model.enums.EventStatus;
import model.enums.RegistrationStatus;
import repository.EventRepository;
import repository.PaymentRepository;
import service.AnnouncementService;
import service.RegistrationService;
import service.ServiceFactory;
import ui.common.ReportTablePanel;
import ui.common.UIHelper;
import util.DateTimeUtil;

public class MyRegistrationsPanel extends JPanel {
    private final RegistrationService registrationService;
    private final AnnouncementService announcementService;
    private final EventRepository eventRepository;
    private final PaymentRepository paymentRepository;
    private final ReportTablePanel tablePanel;

    public MyRegistrationsPanel() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.registrationService = factory.getRegistrationService();
        this.announcementService = factory.getAnnouncementService();
        this.eventRepository = factory.getEventRepository();
        this.paymentRepository = factory.getPaymentRepository();
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(UIHelper.BACKGROUND);
        String[] headers = {
            "Reg ID", "Event ID", "Title", "Event Date", "Reg Date", "Fee (RM)", "Reg Status", "Event Status", "Payment"
        };
        tablePanel = new ReportTablePanel("My Registrations", headers);
        add(tablePanel, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(UIHelper.BACKGROUND);
        JButton refreshBtn = UIHelper.createButton("Refresh");
        JButton announcementsBtn = UIHelper.createButton("View Announcements");
        JButton withdrawBtn = UIHelper.createButton("Withdraw");
        refreshBtn.addActionListener(e -> loadRegistrations());
        announcementsBtn.addActionListener(e -> viewAnnouncementsForSelected());
        withdrawBtn.addActionListener(e -> withdrawSelected());
        actions.add(refreshBtn);
        actions.add(announcementsBtn);
        actions.add(withdrawBtn);
        add(actions, BorderLayout.SOUTH);
        loadRegistrations();
    }

    public void loadRegistrations() {
        try {
            List<Registration> registrations = registrationService.getMyRegistrations();
            List<String[]> rows = new ArrayList<>();
            for (Registration reg : registrations) {
                Event ev = eventRepository.findById(reg.getEventId());
                if (ev == null) {
                    continue;
                }
                String eventDate = ev.getDate() == null ? "-" : DateTimeUtil.formatDate(ev.getDate());
                String regDate = reg.getRegDate() == null ? "-" : DateTimeUtil.formatDate(reg.getRegDate());
                String feeText = ev.getFee() <= 0 ? "Free" : String.format("%.2f", ev.getFee());
                String regStatus = (ev.getStatus() == EventStatus.CANCELLED && reg.getStatus() == RegistrationStatus.REGISTERED) ? "CANCELLED (D6)" : reg.getStatus().name();
                String paymentStatus = resolvePaymentStatus(reg.getId(), ev.getFee());
                rows.add(new String[] {
                    reg.getId(),
                    ev.getId(),
                    ev.getTitle(),
                    eventDate,
                    regDate,
                    feeText,
                    regStatus,
                    ev.getStatus().name(),
                    paymentStatus
                });
            }
            tablePanel.setData(rows);
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void viewAnnouncementsForSelected() {
        String eventId = tablePanel.getSelectedValue(1);
        if (eventId == null) {
            UIHelper.showWarning(this, "Please select a registration from the table first.");
            return;
        }
        try {
            List<Announcement> announcements = announcementService.getAnnouncementsForEvent(eventId);
            if (announcements.isEmpty()) {
                UIHelper.showInfo(this, "No announcements posted for " + eventId + " yet.");
                return;
            }
            String[] cols = { "Date", "Title", "Message" };
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            for (Announcement a : announcements) {
                model.addRow(new Object[] { 
                    a.getPostedDate(), a.getTitle(), a.getMessage() 
                });
            }
            JTable table = new JTable(model);
            UIHelper.styleTable(table);
            JScrollPane scroll = new JScrollPane(table);
            scroll.setPreferredSize(new Dimension(560, 220));
            JOptionPane.showMessageDialog(this, scroll, "Announcements - " + eventId, JOptionPane.PLAIN_MESSAGE);
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void withdrawSelected() {
        String regId = tablePanel.getSelectedValue(0);
        if (regId == null) {
            UIHelper.showWarning(this, "Please select a registration from the table first.");
            return;
        }
        if (!UIHelper.confirm(this, "Withdraw registration " + regId + "?")) {
            return;
        }
        try {
            registrationService.withdrawRegistration(regId);
            UIHelper.showInfo(this, "Registration " + regId + " withdrawn.");
            loadRegistrations();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private String resolvePaymentStatus(String registrationId, double fee) throws CEVMSException {
        if (fee <= 0) {
            return "FREE";
        }
        List<Payment> payments = paymentRepository.findBy(p -> registrationId.equals(p.getRegistrationId()));
        if (payments.isEmpty()) {
            return "UNPAID"; // D7
        } return payments.get(payments.size() - 1).getStatus().name();
    }
}
