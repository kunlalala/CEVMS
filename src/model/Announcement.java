package model;

import util.FileUtil;

public class Announcement implements Storable {
    private String id;
    private String eventId; 
    private String title;
    private String message;
    private String postedDate;
    public Announcement(String id, String eventId, String title, String message, String postedDate) {
        this.id = id;
        this.eventId = eventId;
        this.title = title;
        this.message = message;
        this.postedDate = postedDate;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public String getPostedDate() {
        return postedDate;
    }

    public void setPostedDate(String postedDate) {
        this.postedDate = postedDate;
    }

    @Override
    public String toFileString() {
        return FileUtil.joinFields(
            FileUtil.toField(id),
            FileUtil.toField(eventId),
            FileUtil.toField(title),
            FileUtil.toField(message),
            FileUtil.toField(postedDate));
    }

    public static Announcement fromFileString(String line) {
        String[] fields = FileUtil.splitLine(line);
        if (fields.length !=5) {
            throw new IllegalArgumentException("Expected 5 fields for Announcement but found " + fields.length);
        }
        return new Announcement(
            FileUtil.fromField(fields[0]),
            FileUtil.fromField(fields[1]),
            FileUtil.fromField(fields[2]),
            FileUtil.fromField(fields[3]),
            FileUtil.fromField(fields[4]));
    }
}
