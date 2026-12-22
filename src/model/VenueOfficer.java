package model;

import model.enums.Role;

/**
 * Venue Officer user.
 */
public class VenueOfficer extends User {

    public VenueOfficer(String id, String name, String email, String password, String phone) {
        super(id, name, email, password, phone);
    }

    @Override
    public Role getRole() {
        return Role.VENUE_OFFICER;
    }

    @Override
    public String getDashboardTitle() {
        return "Venue Officer Dashboard";
    }
}
