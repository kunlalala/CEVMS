package model;

import model.enums.Role;

/**
 * Participant user.
 */
public class Participant extends User {

    public Participant(String id, String name, String email, String password, String phone) {
        super(id, name, email, password, phone);
    }

    @Override
    public Role getRole() {
        return Role.PARTICIPANT;
    }

    @Override
    public String getDashboardTitle() {
        return "Participant Dashboard";
    }
}
