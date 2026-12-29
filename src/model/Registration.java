package model;

import model.enums.RegistrationStatus;
import util.DateTimeUtil;
import util.FileUtil;

import java.time.LocalDate;

/**
 * Registration entity. Only regStatus is stored here; payment status is NOT a field of
 * Registration and must be derived from PaymentRepository by registrationId.
 *
 * File format: id|eventId|participantId|regDate|regStatus
 */
public class Registration implements Storable {

    private String id;
    private String eventId;
    private String participantId;
    private LocalDate regDate;
    private RegistrationStatus status;

    public Registration(String id, String eventId, String participantId,
                        LocalDate regDate, RegistrationStatus status) {
        this.id = id;
        this.eventId = eventId;
        this.participantId = participantId;
        this.regDate = regDate;
        this.status = status;
    }

    @Override
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getParticipantId() {
        return participantId;
    }

    public void setParticipantId(String participantId) {
        this.participantId = participantId;
    }

    public LocalDate getRegDate() {
        return regDate;
    }

    public void setRegDate(LocalDate regDate) {
        this.regDate = regDate;
    }

    public RegistrationStatus getStatus() {
        return status;
    }

    public void setStatus(RegistrationStatus status) {
        this.status = status;
    }

    public boolean isWithdrawn() {
        return status == RegistrationStatus.WITHDRAWN;
    }

    @Override
    public String toFileString() {
        return FileUtil.joinFields(
                FileUtil.toField(id),
                FileUtil.toField(eventId),
                FileUtil.toField(participantId),
                regDate == null ? FileUtil.NULL_PLACEHOLDER : DateTimeUtil.formatDate(regDate),
                status == null ? FileUtil.NULL_PLACEHOLDER : status.name());
    }

    public static Registration fromFileString(String line) {
        String[] f = FileUtil.splitLine(line);
        if (f.length < 5) {
            throw new IllegalArgumentException("Expected 5 fields for Registration but found " + f.length);
        }
        String id = FileUtil.fromField(f[0]);
        String eventId = FileUtil.fromField(f[1]);
        String participantId = FileUtil.fromField(f[2]);
        LocalDate regDate = null;
        String dateText = FileUtil.fromField(f[3]);
        if (dateText != null) {
            try {
                regDate = LocalDate.parse(dateText, DateTimeUtil.DATE_FORMAT);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid registration date: " + f[3]);
            }
        }
        RegistrationStatus status = RegistrationStatus.valueOf(f[4].trim());
        return new Registration(id, eventId, participantId, regDate, status);
    }
}
