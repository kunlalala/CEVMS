package model;

/**
 * Payment submission entity. method is a model.enums.PaymentMethod, status is a
 * model.enums.PaymentStatus. Refunds are NOT stored in a separate entity: a refund is
 * always a full refund recorded by changing this payment's status to REFUNDED
 * (verifiedBy = Finance Officer, remarks = reason).
 * TODO: private fields, constructor, getters/setters, implements Storable.
 */
public class Payment {
}
