package ui.organiser;

import ui.common.BaseDashboard;

public class OrganiserDashboard extends BaseDashboard {
    private final MyEventsPanel myEventsPanel;
    public OrganiserDashboard() {
        myEventsPanel = new MyEventsPanel();
        addTab("My Events", myEventsPanel);
        addTab("Propose Event", new ProposalFormPanel());
        addTab("Venue Requests", new VenueRequestPanel());
        addTab("Registration", new RegistrationControlPanel());
        addTab("Attendance", new AttendancePanel());
        addTab("Announcements", new AnnouncementPanel());
        addTab("Event Feedback", new EventFeedbackPanel());
        tabbedPane.addChangeListener(e -> {
            if (tabbedPane.getSelectedComponent() == myEventsPanel) {
                myEventsPanel.loadEvents();
            }
        });
    }
}
