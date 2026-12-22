package model;

import model.enums.Role;

/**
 * Event Manager user.
 */
public class EventManager extends User {

    public EventManager(String id, String name, String email, String password, String phone) {
        super(id, name, email, password, phone);
    }

    @Override
    public Role getRole() {
        return Role.EVENT_MANAGER;
    }

    @Override
    public String getDashboardTitle() {
        return "Event Manager Dashboard";
    }
}
