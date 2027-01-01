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
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import model.AttendanceRecord;
import model.Event;
import model.Feedback;
import model.Registration;
import model.enums.EventStatus;
import model.enums.Rating;
import model.enums.RegistrationStatus;
import repository.EventRepository;
import service.AttendanceService;
import service.FeedbackService;
import service.RegistrationService;
import service.ServiceFactory;
import ui.common.ReportTablePanel;
import ui.common.UIHelper;
import util.DateTimeUtil;

public class EventHistoryPanel extends JPanel {
    private final RegistrationService registrationService;
    private final AttendanceService attendanceService;
    private final FeedbackService feedbackService;
    private final EventRepository eventRepository;
    private final ReportTablePanel tablePanel;

    public EventHistoryPanel() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.registrationService = factory.getRegistrationService();
        this.attendanceService = factory.getAttendanceService();
        this.feedbackService = factory.getFeedbackService();
        this.eventRepository = factory.getEventRepository();
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(UIHelper.BACKGROUND);
        String[] headers = {
            "Reg ID", "Event ID", "Title", "Date", "Reg Status", "Event State", "Attendance", "Feedback"
        };
        tablePanel = new ReportTablePanel("Event History", headers);
        add(tablePanel, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setBackground(UIHelper.BACKGROUND);
        JButton refreshBtn = UIHelper.createButton("Refresh");
        JButton feedbackBtn = UIHelper.createPrimaryButton("Submit Feedback");
        refreshBtn.addActionListener(e -> loadHistory());
        feedbackBtn.addActionListener(e -> submitFeedbackForSelected());
        actions.add(refreshBtn);
        actions.add(feedbackBtn);
        add(actions, BorderLayout.SOUTH);
        loadHistory();
    }

    public void loadHistory() {
        try {
            List<Registration> registrations = registrationService.getMyRegistrations();
            List<String[]> rows = new ArrayList<>();
            for (Registration reg : registrations) {
                Event ev = eventRepository.findById(reg.getEventId());
                if (ev == null) {
                    continue;
                }
                String dateText = ev.getDate() == null ? "-" : DateTimeUtil.formatDate(ev.getDate());
                String endTimeText = ev.getEndTime() == null ? "23:59" : DateTimeUtil.formatTime(ev.getEndTime());
                boolean isCompleted = ev.getStatus() == EventStatus.APPROVED && ev.getDate() != null && DateTimeUtil.isPast(dateText, endTimeText);
                if (!isCompleted && ev.getStatus() != EventStatus.CANCELLED && reg.getStatus() != RegistrationStatus.WITHDRAWN) {
                    continue;
                }
                String eventState = isCompleted ? "COMPLETED" : ev.getStatus().name();
                AttendanceRecord attendance = attendanceService.getByRegistrationId(reg.getId());
                String attendanceText = attendance == null ? "NOT RECORDED" : attendance.getStatus().name();
                Feedback feedback = feedbackService.getByRegistrationId(reg.getId());
                String feedbackText = feedback == null ? "-" : feedback.getRating().toString() + " (" + feedback.getSubmittedDate() + ")";
                rows.add(new String[] {
                    reg.getId(),
                    ev.getId(),
                    ev.getTitle(),
                    dateText,
                    reg.getStatus().name(),
                    eventState,
                    attendanceText,
                    feedbackText
                });
            } tablePanel.setData(rows);
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void submitFeedbackForSelected() {
        String regId = tablePanel.getSelectedValue(0);
        if (regId == null) {
            UIHelper.showWarning(this, "Please select a registration from the table first.");
            return;
        }

        JComboBox<Rating> ratingBox = new JComboBox<>(Rating.values());
        ratingBox.setSelectedItem(Rating.FIVE);
        JTextArea commentArea = new JTextArea(3, 25);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        JPanel form = new JPanel(new BorderLayout(8, 8));
        JPanel ratingRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        ratingRow.add(new JLabel("Rating:"));
        ratingRow.add(ratingBox);
        form.add(ratingRow, BorderLayout.NORTH);
        JPanel commentRow = new JPanel(new BorderLayout(4, 4));
        commentRow.add(new JLabel("Comment (optional):"), BorderLayout.NORTH);
        commentRow.add(new JScrollPane(commentArea), BorderLayout.CENTER);
        form.add(commentRow, BorderLayout.CENTER);
        int choice = JOptionPane.showConfirmDialog(this, form, "Submit Feedback (" + regId + ")", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        Rating selectedRating = (Rating) ratingBox.getSelectedItem();
        try {
            feedbackService.submitFeedback(regId, selectedRating, commentArea.getText());
            UIHelper.showInfo(this, "Feedback submitted for " + regId + ".");
            loadHistory();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }
}
