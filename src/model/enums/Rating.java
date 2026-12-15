package model.enums;

/**
 * Feedback rating values (must match the text used in the .txt data files).
 * ONE..FIVE map to numeric ratings 1..5.
 */
public enum Rating {
    ONE(1, "Poor"),
    TWO(2, "Fair"),
    THREE(3, "Average"),
    FOUR(4, "Good"),
    FIVE(5, "Excellent");

    private final int value;
    private final String label;

    Rating(int value, String label) {
        this.value = value;
        this.label = label;
    }

    public int getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public static Rating fromValue(int value) {
        for (Rating r : values()) {
            if (r.value == value) {
                return r;
            }
        }
        throw new IllegalArgumentException("Rating must be between 1 and 5: " + value);
    }

    @Override
    public String toString() {
        return value + " - " + label;
    }
}
