package model;

import model.enums.EventStatus;
import model.enums.RegistrationOpen;
import util.DateTimeUtil;
import util.FileUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;

/**
 * Event entity.
 * File format: id|title|description|categoryId|date|start|end|fee|capacity|organiserId|eventStatus|remarks|registrationOpen
 */
public class Event implements Storable {

    private String id;
    private String title;
    private String description;
    private String categoryId;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private double fee;
    private int capacity;
    private String organiserId;
    private EventStatus status;
    private String remarks;
    private RegistrationOpen registrationOpen;

    public Event(String id, String title, String description, String categoryId,
                 LocalDate date, LocalTime startTime, LocalTime endTime, double fee,
                 int capacity, String organiserId, EventStatus status, String remarks,
                 RegistrationOpen registrationOpen) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.categoryId = categoryId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.fee = fee;
        this.capacity = capacity;
        this.organiserId = organiserId;
        this.status = status;
        this.remarks = remarks;
        this.registrationOpen = registrationOpen;
    }

    @Override
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public double getFee() {
        return fee;
    }

    public void setFee(double fee) {
        this.fee = fee;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public String getOrganiserId() {
        return organiserId;
    }

    public void setOrganiserId(String organiserId) {
        this.organiserId = organiserId;
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setStatus(EventStatus status) {
        this.status = status;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public RegistrationOpen getRegistrationOpen() {
        return registrationOpen;
    }

    public void setRegistrationOpen(RegistrationOpen registrationOpen) {
        this.registrationOpen = registrationOpen;
    }

    public boolean isCancelled() {
        return status == EventStatus.CANCELLED;
    }

    /**
     * D5: completed = stored status APPROVED and the event end date/time is in the past.
     */
    public boolean isCompleted() {
        if (status != EventStatus.APPROVED || date == null || endTime == null) {
            return false;
        }
        return LocalDateTime.of(date, endTime).isBefore(LocalDateTime.now());
    }

    @Override
    public String toFileString() {
        return FileUtil.joinFields(
                FileUtil.toField(id),
                FileUtil.toField(title),
                FileUtil.toField(description),
                FileUtil.toField(categoryId),
                date == null ? FileUtil.NULL_PLACEHOLDER : DateTimeUtil.formatDate(date),
                startTime == null ? FileUtil.NULL_PLACEHOLDER : DateTimeUtil.formatTime(startTime),
                endTime == null ? FileUtil.NULL_PLACEHOLDER : DateTimeUtil.formatTime(endTime),
                String.format(Locale.US, "%.2f", fee),
                String.valueOf(capacity),
                FileUtil.toField(organiserId),
                status == null ? FileUtil.NULL_PLACEHOLDER : status.name(),
                FileUtil.toField(remarks),
                registrationOpen == null ? FileUtil.NULL_PLACEHOLDER : registrationOpen.name());
    }

    public static Event fromFileString(String line) {
        String[] f = FileUtil.splitLine(line);
        if (f.length < 13) {
            throw new IllegalArgumentException("Expected 13 fields for Event but found " + f.length);
        }
        String id = FileUtil.fromField(f[0]);
        String title = FileUtil.fromField(f[1]);
        String description = FileUtil.fromField(f[2]);
        String categoryId = FileUtil.fromField(f[3]);
        LocalDate date = parseDate(f[4]);
        LocalTime startTime = parseTime(f[5]);
        LocalTime endTime = parseTime(f[6]);
        double fee;
        int capacity;
        try {
            fee = Double.parseDouble(f[7].trim());
            capacity = Integer.parseInt(f[8].trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid fee or capacity: " + f[7] + " / " + f[8]);
        }
        String organiserId = FileUtil.fromField(f[9]);
        EventStatus status = EventStatus.valueOf(f[10].trim());
        String remarks = FileUtil.fromField(f[11]);
        String openText = FileUtil.fromField(f[12]);
        RegistrationOpen registrationOpen = openText == null ? null : RegistrationOpen.valueOf(openText);
        return new Event(id, title, description, categoryId, date, startTime, endTime,
                fee, capacity, organiserId, status, remarks, registrationOpen);
    }

    private static LocalDate parseDate(String text) {
        String value = FileUtil.fromField(text);
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value, DateTimeUtil.DATE_FORMAT);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid event date: " + text);
        }
    }

    private static LocalTime parseTime(String text) {
        String value = FileUtil.fromField(text);
        if (value == null) {
            return null;
        }
        try {
            return LocalTime.parse(value, DateTimeUtil.TIME_FORMAT);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid event time: " + text);
        }
    }
}
