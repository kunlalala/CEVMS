package util;

import java.util.Collection;

/**
 * Generates prefixed IDs such as E001, U001.
 * The next ID is the highest existing number for the same prefix + 1.
 */
public final class IdGenerator {

    public static final String PREFIX_USER = "U";
    public static final String PREFIX_EVENT = "E";
    public static final String PREFIX_REGISTRATION = "R";
    public static final String PREFIX_PAYMENT = "PY";
    public static final String PREFIX_VENUE = "V";
    public static final String PREFIX_BOOKING = "B";
    public static final String PREFIX_ATTENDANCE = "A";
    public static final String PREFIX_FEEDBACK = "F";
    public static final String PREFIX_ANNOUNCEMENT = "AN";
    public static final String PREFIX_CATEGORY = "C";
    public static final String PREFIX_POLICY = "P";

    private IdGenerator() {
    }

    public static String nextId(String prefix, Collection<String> existingIds) {
        int max = 0;
        if (existingIds != null) {
            for (String id : existingIds) {
                if (id == null || !id.startsWith(prefix)) {
                    continue;
                }
                String numberPart = id.substring(prefix.length());
                try {
                    max = Math.max(max, Integer.parseInt(numberPart));
                } catch (NumberFormatException ignored) {
                    // ignore IDs that do not end with a number
                }
            }
        }
        return String.format("%s%03d", prefix, max + 1);
    }
}
