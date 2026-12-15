package model.enums;

/**
 * PaymentMethod values (must match the text used in the .txt data files).
 */
public enum PaymentMethod {
    ONLINE_BANKING("Online Banking"),
    CREDIT_CARD("Credit Card"),
    E_WALLET("E-Wallet");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
