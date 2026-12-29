package service;

import exception.DataAccessException;
import model.enums.EventStatus;
import model.enums.RegistrationStatus;
import util.DateTimeUtil;
import util.FileUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Read-only view of events and registrations needed by the Finance module.
 *
 * NOTE: This is a temporary bridge because Event/Registration models and their
 * repositories are owned by other team members and are not implemented yet on this
 * branch. Once those repositories are implemented, PaymentService can switch to
 * EventRepository / RegistrationRepository without changing its public API.
 */
public class FinanceLookup {

    public static final class EventInfo {
        private final String id;
        private final String title;
        private final LocalDate date;
        private final LocalTime startTime;
        private final LocalTime endTime;
        private final double fee;
        private final EventStatus status;
        private final String organiserId;

        EventInfo(String id, String title, LocalDate date, LocalTime startTime, LocalTime endTime,
                  double fee, EventStatus status, String organiserId) {
            this.id = id;
            this.title = title;
            this.date = date;
            this.startTime = startTime;
            this.endTime = endTime;
            this.fee = fee;
            this.status = status;
            this.organiserId = organiserId;
        }

        public String getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public LocalDate getDate() {
            return date;
        }

        public LocalTime getStartTime() {
            return startTime;
        }

        public LocalTime getEndTime() {
            return endTime;
        }

        public double getFee() {
            return fee;
        }

        public EventStatus getStatus() {
            return status;
        }

        public String getOrganiserId() {
            return organiserId;
        }

        public boolean isCancelled() {
            return status == EventStatus.CANCELLED;
        }

        /**
         * D5: completed = APPROVED and the event end date/time is in the past.
         */
        public boolean isCompleted() {
            if (status != EventStatus.APPROVED || date == null || endTime == null) {
                return false;
            }
            return LocalDateTime.of(date, endTime).isBefore(LocalDateTime.now());
        }
    }

    public static final class RegistrationInfo {
        private final String id;
        private final String eventId;
        private final String participantId;
        private final RegistrationStatus status;

        RegistrationInfo(String id, String eventId, String participantId, RegistrationStatus status) {
            this.id = id;
            this.eventId = eventId;
            this.participantId = participantId;
            this.status = status;
        }

        public String getId() {
            return id;
        }

        public String getEventId() {
            return eventId;
        }

        public String getParticipantId() {
            return participantId;
        }

        public RegistrationStatus getStatus() {
            return status;
        }

        public boolean isWithdrawn() {
            return status == RegistrationStatus.WITHDRAWN;
        }
    }

    private static final String EVENTS_FILE = "events.txt";
    private static final String REGISTRATIONS_FILE = "registrations.txt";

    public Map<String, EventInfo> loadEvents() throws DataAccessException {
        Map<String, EventInfo> events = new LinkedHashMap<>();
        List<String> lines = FileUtil.readLines(EVENTS_FILE);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            try {
                String[] f = FileUtil.splitLine(line);
                if (f.length < 13) {
                    throw new IllegalArgumentException("Expected 13 fields for Event but found " + f.length);
                }
                EventInfo info = new EventInfo(
                        FileUtil.fromField(f[0]),
                        FileUtil.fromField(f[1]),
                        DateTimeUtil.parseDate(f[4]),
                        DateTimeUtil.parseTime(f[5]),
                        DateTimeUtil.parseTime(f[6]),
                        Double.parseDouble(f[7].trim()),
                        EventStatus.valueOf(f[10].trim()),
                        FileUtil.fromField(f[9]));
                events.put(info.getId(), info);
            } catch (Exception e) {
                throw new DataAccessException("Malformed record in " + EVENTS_FILE
                        + " at line " + (i + 1) + ": " + e.getMessage());
            }
        }
        return events;
    }

    // id + info map
    public Map<String, RegistrationInfo> loadRegistrations() throws DataAccessException {
        Map<String, RegistrationInfo> registrations = new LinkedHashMap<>();
        List<String> lines = FileUtil.readLines(REGISTRATIONS_FILE);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            try {
                String[] f = FileUtil.splitLine(line);
                if (f.length < 5) {
                    throw new IllegalArgumentException("Expected 5 fields for Registration but found " + f.length);
                }
                RegistrationInfo info = new RegistrationInfo(
                        FileUtil.fromField(f[0]),
                        FileUtil.fromField(f[1]),
                        FileUtil.fromField(f[2]),
                        RegistrationStatus.valueOf(f[4].trim()));
                registrations.put(info.getId(), info);
            } catch (Exception e) {
                throw new DataAccessException("Malformed record in " + REGISTRATIONS_FILE
                        + " at line " + (i + 1) + ": " + e.getMessage());
            }
        }
        return registrations;
    }

    public void updateEventFee(String eventId, double newFee) throws DataAccessException {
        List<String> lines = FileUtil.readLines(EVENTS_FILE);
        boolean updated = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            String[] f = FileUtil.splitLine(line);
            if (f.length >= 8 && eventId.equals(FileUtil.fromField(f[0]))) {
                f[7] = String.format(Locale.US, "%.2f", newFee);
                lines.set(i, FileUtil.joinFields(f));
                updated = true;
                break;
            }
        }
        if (!updated) {
            throw new DataAccessException("Event not found in " + EVENTS_FILE + ": " + eventId);
        }
        FileUtil.writeLines(EVENTS_FILE, lines);
    }
}