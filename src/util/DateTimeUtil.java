package util;

import exception.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Parsing and formatting dates and times (yyyy-MM-dd, HH:mm).
 */
public final class DateTimeUtil {

    public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private DateTimeUtil() {
    }

    // Return Date object (overloading)
    public static LocalDate parseDate(String text) throws ValidationException {
        return parseDate(text, "Date"); 
    }

    // Return Date object
    public static LocalDate parseDate(String text, String fieldName) throws ValidationException {
        String value = Validator.requireNonEmpty(text, fieldName);
        try {
            return LocalDate.parse(value, DATE_FORMAT);
        } catch (DateTimeParseException e) {
            throw new ValidationException(fieldName + " must be in yyyy-MM-dd format.");
        }
    }

    public static LocalTime parseTime(String text) throws ValidationException {
        return parseTime(text, "Time");
    }

    public static LocalTime parseTime(String text, String fieldName) throws ValidationException {
        String value = Validator.requireNonEmpty(text, fieldName);
        try {
            return LocalTime.parse(value, TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new ValidationException(fieldName + " must be in HH:mm (24h) format.");
        }
    }

    public static LocalDateTime parseDateTime(String date, String time) throws ValidationException {
        return LocalDateTime.of(parseDate(date, "Date"), parseTime(time, "Time"));
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "" : DATE_FORMAT.format(date);
    }

    public static String formatTime(LocalTime time) {
        return time == null ? "" : TIME_FORMAT.format(time);
    }

    // return LocalDate object
    public static LocalDate todayDate() {
        return LocalDate.now();
    }

    // return string like "2026-12-21"
    public static String today() {
        return formatDate(LocalDate.now());
    }

    public static boolean isPast(String date, String time) throws ValidationException {
        return parseDateTime(date, time).isBefore(LocalDateTime.now());
    }

    public static boolean isPastDate(String date) throws ValidationException {
        return parseDate(date).isBefore(LocalDate.now());
    }

    public static long daysBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to);
    }

    /**
     * True when "today" is still before the deadline: eventDate minus daysBefore.
     */
    public static boolean isBeforeDeadline(String eventDate, int daysBefore, LocalDate today) throws ValidationException {
        LocalDate deadline = parseDate(eventDate).minusDays(daysBefore);
        return today.isBefore(deadline);
    }
}
