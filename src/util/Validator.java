package util;

import exception.ValidationException;

/**
 * Input validation (empty, text safety, email, number, amount, rating).
 */
public final class Validator {

    private static final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    private Validator() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static String requireNonEmpty(String value, String fieldName) throws ValidationException {
        if (isBlank(value)) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String requireSafeText(String value, String fieldName) throws ValidationException {
        String text = value == null ? "" : value.trim();
        if (FileUtil.hasForbiddenCharacters(text)) {
            throw new ValidationException(fieldName + " must not contain '|' or line breaks.");
        }
        return text;
    }

    /**
     * Required text: non-empty and safe for the .txt file format.
     */
    public static String requireText(String value, String fieldName) throws ValidationException {
        String text = requireNonEmpty(value, fieldName);
        return requireSafeText(text, fieldName);
    }

    // For optional field e.g. remark
    public static String optionalText(String value, String fieldName) throws ValidationException {
        if (isBlank(value)) {
            return null;
        }
        return requireSafeText(value, fieldName);
    }

    public static String requireEmail(String email) throws ValidationException {
        String value = requireText(email, "Email");
        if (!value.matches(EMAIL_REGEX)) {
            throw new ValidationException("Email format is invalid.");
        }
        return value.toLowerCase();
    }

    // parseInt with number size check
    public static int parseInt(String value, String fieldName, int min, int max) throws ValidationException {
        String text = requireNonEmpty(value, fieldName);
        int number;
        try {
            number = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a whole number.");
        }
        if (number < min || number > max) {
            throw new ValidationException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return number;
    }

    public static double parseAmount(String value, String fieldName) throws ValidationException {
        String text = requireNonEmpty(value, fieldName);
        double amount;
        try {
            amount = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid amount.");
        }
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount < 0) {
            throw new ValidationException(fieldName + " cannot be negative.");
        }
        return amount;
    }

    public static int requireRating(int rating) throws ValidationException {
        if (rating < 1 || rating > 5) {
            throw new ValidationException("Rating must be between 1 and 5.");
        }
        return rating;
    }
}
