package model;

import model.enums.Role;

/**
 * Event Organiser user.
 */
public class EventOrganiser extends User {

    public EventOrganiser(String id, String name, String email, String password, String phone) {
        super(id, name, email, password, phone);
    }

    @Override
    public Role getRole() {
        return Role.EVENT_ORGANISER;
    }

    @Override
    public String getDashboardTitle() {
        return "Event Organiser Dashboard";
    }
}
