package model;

import model.enums.Rating;
import util.FileUtil;

public class Feedback implements Storable {
    private String id;
    private String registrationId;
    private Rating rating;
    private String comment;
    private String submittedDate;

    public Feedback(String id, String registrationId, Rating rating, String comment, String submittedDate) {
        this.id = id;
        this.registrationId = registrationId;
        this.rating = rating;
        this.comment = comment;
        this.submittedDate = submittedDate;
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

    public Rating getRating() {
        return rating;
    }

    public void setRating(Rating rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getSubmittedDate() {
        return submittedDate;
    }

    public void setSubmittedDate(String submittedDate) {
        this.submittedDate = submittedDate;
    }

    @Override
    public String toFileString() {
        return FileUtil.joinFields(
                FileUtil.toField(id),
                FileUtil.toField(registrationId),
                rating.name(),
                FileUtil.toField(comment),
                FileUtil.toField(submittedDate));
    }

    public static Feedback fromFileString(String line) {
        String[] fields = FileUtil.splitLine(line);
        if (fields.length != 5) {
            throw new IllegalArgumentException(
                    "Expected 5 fields for Feedback but found " + fields.length);
        }
        return new Feedback(
                FileUtil.fromField(fields[0]),
                FileUtil.fromField(fields[1]),
                Rating.valueOf(FileUtil.fromField(fields[2])),
                FileUtil.fromField(fields[3]),
                FileUtil.fromField(fields[4]));
    }
}
