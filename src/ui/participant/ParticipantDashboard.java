package ui.participant;

import ui.common.BaseDashboard;

public class ParticipantDashboard extends BaseDashboard {
    public ParticipantDashboard() {
        EventSearchPanel searchPanel = new EventSearchPanel();
        MyRegistrationsPanel registrationsPanel = new MyRegistrationsPanel();
        PaymentSubmitPanel paymentPanel = new PaymentSubmitPanel();
        EventHistoryPanel historyPanel = new EventHistoryPanel();
        FeedbackFormPanel feedbackPanel = new FeedbackFormPanel();
        addTab("Browse Events", searchPanel);
        addTab("My Registrations", registrationsPanel);
        addTab("Submit Payment", paymentPanel);
        addTab("Event History", historyPanel);
        addTab("Submit Feedback", feedbackPanel);
        tabbedPane.addChangeListener(e -> {
            var selected = tabbedPane.getSelectedComponent();
            if (selected == searchPanel) {
                searchPanel.loadEvents();
            } else if (selected == registrationsPanel) {
                registrationsPanel.loadRegistrations();
            } else if (selected == paymentPanel) {
                paymentPanel.loadPayableRegistrations();
            } else if (selected == historyPanel) {
                historyPanel.loadHistory();
            } else if (selected == feedbackPanel) {
                feedbackPanel.loadEligibleRegistrations();
            }
        });
    }
}
