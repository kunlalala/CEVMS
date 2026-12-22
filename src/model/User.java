package model;

import model.enums.Role;
import util.FileUtil;

/**
 * Abstract base class for all system users.
 * User file format: id|role|name|email|password|phone
 */
public abstract class User implements Storable {

    private String id;
    private String name;
    private String email;
    private String password;
    private String phone;

    protected User(String id, String name, String email, String password, String phone) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.phone = phone;
    }

    public abstract Role getRole();

    public abstract String getDashboardTitle();

    @Override
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    @Override
    public String toFileString() {
        return FileUtil.joinFields(
                FileUtil.toField(id),
                getRole().name(),
                FileUtil.toField(name),
                FileUtil.toField(email),
                FileUtil.toField(password),
                FileUtil.toField(phone));
    }

    public static User fromFileString(String line) {
        String[] fields = FileUtil.splitLine(line);
        if (fields.length < 6) {
            throw new IllegalArgumentException("Expected 6 fields for User but found " + fields.length);
        }
        String id = FileUtil.fromField(fields[0]);
        Role role = Role.valueOf(fields[1].trim());
        String name = FileUtil.fromField(fields[2]);
        String email = FileUtil.fromField(fields[3]);
        String password = FileUtil.fromField(fields[4]);
        String phone = FileUtil.fromField(fields[5]);
        return switch (role) {
            case EVENT_MANAGER -> new EventManager(id, name, email, password, phone);
            case EVENT_ORGANISER -> new EventOrganiser(id, name, email, password, phone);
            case PARTICIPANT -> new Participant(id, name, email, password, phone);
            case VENUE_OFFICER -> new VenueOfficer(id, name, email, password, phone);
            case FINANCE_OFFICER -> new FinanceOfficer(id, name, email, password, phone);
        };
    }
}
