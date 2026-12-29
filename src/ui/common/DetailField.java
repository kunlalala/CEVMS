package ui.common;

/**
 * One field shown in the details panel of DetailTablePanel.
 * - readOnly: no edit icon
 * - editable: active edit icon, field can be edited
 * - blocked: dimmed edit icon; clicking it shows the blockedReason
 */
public class DetailField {

    private final String key;
    private final String label;
    private final String value;
    private final boolean editable;
    private final String blockedReason;

    private DetailField(String key, String label, String value, boolean editable, String blockedReason) {
        this.key = key;
        this.label = label;
        this.value = value == null ? "" : value;
        this.editable = editable;
        this.blockedReason = blockedReason;
    }

    public static DetailField readOnly(String key, String label, String value) {
        return new DetailField(key, label, value, false, null);
    }

    public static DetailField editable(String key, String label, String value) {
        return new DetailField(key, label, value, true, null);
    }

    public static DetailField blocked(String key, String label, String value, String blockedReason) {
        return new DetailField(key, label, value, false,
                blockedReason == null ? "This field cannot be edited." : blockedReason);
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public String getValue() {
        return value;
    }

    public boolean isEditable() {
        return editable;
    }

    public String getBlockedReason() {
        return blockedReason;
    }
}
