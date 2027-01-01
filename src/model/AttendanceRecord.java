package model;

import model.enums.*;
import util.FileUtil;

public class AttendanceRecord implements Storable{
    private String id;
    private String registrationId;
    private AttendanceStatus status;
    private String recordedDate;

    public AttendanceRecord(String id, String registrationId, AttendanceStatus status, String recordedDate) {
        this.id = id;
        this.registrationId = registrationId;
        this.status = status;
        this.recordedDate = recordedDate;
    }

    @Override
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRegistrationId() {
        return registrationId;
    }

    public void setRegistrationId(String registrationId) {
        this.registrationId = registrationId;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public String getRecordedDate() {
        return recordedDate;
    }

    public void setRecordedDate(String recordedDate) {
        this.recordedDate = recordedDate;
    }

    @Override
    public String toFileString() {
        return FileUtil.joinFields(
            FileUtil.toField(id),
            FileUtil.toField(registrationId),
            status.name(),
            FileUtil.toField(recordedDate)
        );
    }

    public static AttendanceRecord fromFileString(String line) {
        String[] fields = FileUtil.splitLine(line);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Expected 4 fields for Attendance Record but found " + fields.length);
        }
        return new AttendanceRecord(
            FileUtil.fromField(fields[0]),
            FileUtil.fromField(fields[1]),
            AttendanceStatus.valueOf(FileUtil.fromField(fields[2])),
            FileUtil.fromField(fields[3])
        );
    }
}
