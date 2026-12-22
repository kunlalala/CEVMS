package model;

import model.enums.Role;

/**
 * Finance Officer user.
 */
public class FinanceOfficer extends User {

    public FinanceOfficer(String id, String name, String email, String password, String phone) {
        super(id, name, email, password, phone);
    }

    @Override
    public Role getRole() {
        return Role.FINANCE_OFFICER;
    }

    @Override
    public String getDashboardTitle() {
        return "Finance Officer Dashboard";
    }
}
