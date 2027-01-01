package ui.participant;

import exception.CEVMSException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import model.Event;
import model.Registration;
import model.enums.Rating;
import repository.EventRepository;
import service.AttendanceService;
import service.FeedbackService;
import service.RegistrationService;
import service.ServiceFactory;
import ui.common.UIHelper;

public class FeedbackFormPanel extends JPanel {
    private final RegistrationService registrationService;
    private final AttendanceService attendanceService;
    private final FeedbackService feedbackService;
    private final EventRepository eventRepository;
    private final JComboBox<RegistrationItem> registrationBox = new JComboBox<>();
    private final JComboBox<Rating> ratingBox = new JComboBox<>(Rating.values());
    private final JTextArea commentArea = new JTextArea(4, 28);
    private final JButton submitBtn = UIHelper.createPrimaryButton("Submit Feedback");

    public FeedbackFormPanel() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.registrationService = factory.getRegistrationService();
        this.attendanceService = factory.getAttendanceService();
        this.feedbackService = factory.getFeedbackService();
        this.eventRepository = factory.getEventRepository();
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setBackground(UIHelper.BACKGROUND);
        JPanel form = new JPanel(new GridBagLayout());
        UIHelper.styleCard(form);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        int row = 0;
        addRow(form, gbc, row++, "Eligible Event", registrationBox);
        addRow(form, gbc, row++, "Rating", ratingBox);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        addRow(form, gbc, row++, "Comment (optional)", new JScrollPane(commentArea));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setBackground(Color.WHITE);
        JButton refreshBtn = UIHelper.createButton("Refresh");
        JButton clearBtn = UIHelper.createButton("Clear");
        buttons.add(submitBtn);
        buttons.add(refreshBtn);
        buttons.add(clearBtn);
        gbc.gridx = 1;
        gbc.gridy = row;
        form.add(buttons, gbc);
        add(form, BorderLayout.NORTH);
        submitBtn.addActionListener(e -> submitFeedback());
        refreshBtn.addActionListener(e -> loadEligibleRegistrations());
        clearBtn.addActionListener(e -> resetForm());
        ratingBox.setSelectedItem(Rating.FIVE);
        loadEligibleRegistrations();
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        form.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        form.add(field, gbc);
    }

    public void loadEligibleRegistrations() {
        registrationBox.removeAllItems();
        try {
            List<Registration> registrations = registrationService.getMyRegistrations();
            for (Registration reg : registrations) {
                if (!attendanceService.isPresent(reg.getId())) {
                    continue;
                }
                if (feedbackService.getByRegistrationId(reg.getId()) != null) {
                    continue;
                }
                Event ev = eventRepository.findById(reg.getEventId());
                String title = ev != null ? ev.getTitle() : reg.getEventId();
                registrationBox.addItem(new RegistrationItem(reg.getId(), title));
            } submitBtn.setEnabled(registrationBox.getItemCount() > 0);
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void submitFeedback() {
        RegistrationItem selected = (RegistrationItem) registrationBox.getSelectedItem();
        if (selected == null) {
            UIHelper.showWarning(this, "No eligible event available for feedback.");
            return;
        }
        Rating rating = (Rating) ratingBox.getSelectedItem();
        try {
            feedbackService.submitFeedback(selected.registrationId, rating, commentArea.getText());
            UIHelper.showInfo(this, "Thank you! Feedback submitted for " + selected.eventTitle + ".");
            resetForm();
            loadEligibleRegistrations();
        } catch (CEVMSException ex) {
            UIHelper.showError(this, ex.getMessage());
        }
    }

    private void resetForm() {
        ratingBox.setSelectedItem(Rating.FIVE);
        commentArea.setText("");
    }

    private static class RegistrationItem {
        private final String registrationId;
        private final String eventTitle;
        RegistrationItem(String registrationId, String eventTitle) {
            this.registrationId = registrationId;
            this.eventTitle = eventTitle;
        }

        @Override
        public String toString() {
            return registrationId + " - " + eventTitle;
        }
    }
}
