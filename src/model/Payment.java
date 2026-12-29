package model;

import model.enums.PaymentMethod;
import model.enums.PaymentStatus;
import util.DateTimeUtil;
import util.FileUtil;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Payment submission entity. method is a model.enums.PaymentMethod, status is a
 * model.enums.PaymentStatus. Refunds are NOT stored in a separate entity: a refund is
 * always a full refund recorded by changing this payment's status to REFUNDED
 * (verifiedBy = Finance Officer, remarks = reason).
 *
 * File format: id|registrationId|amount|method|referenceNo|paymentDate|status|verifiedBy|remarks
 */
public class Payment implements Storable {

    private String id;
    private String registrationId;
    private double amount;
    private PaymentMethod method;
    private String referenceNo;
    private LocalDate paymentDate;
    private PaymentStatus status;
    private String verifiedBy;
    private String remarks;

    public Payment(String id, String registrationId, double amount, PaymentMethod method,
                   String referenceNo, LocalDate paymentDate, PaymentStatus status,
                   String verifiedBy, String remarks) {
        this.id = id;
        this.registrationId = registrationId;
        this.amount = amount;
        this.method = method;
        this.referenceNo = referenceNo;
        this.paymentDate = paymentDate;
        this.status = status;
        this.verifiedBy = verifiedBy;
        this.remarks = remarks;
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

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public void setMethod(PaymentMethod method) {
        this.method = method;
    }

    public String getReferenceNo() {
        return referenceNo;
    }

    public void setReferenceNo(String referenceNo) {
        this.referenceNo = referenceNo;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public String getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(String verifiedBy) {
        this.verifiedBy = verifiedBy;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    @Override
    public String toFileString() {
        return FileUtil.joinFields(
                FileUtil.toField(id),
                FileUtil.toField(registrationId),
                String.format(Locale.US, "%.2f", amount),
                method == null ? FileUtil.NULL_PLACEHOLDER : method.name(),
                FileUtil.toField(referenceNo),
                paymentDate == null ? FileUtil.NULL_PLACEHOLDER : DateTimeUtil.formatDate(paymentDate),
                status == null ? FileUtil.NULL_PLACEHOLDER : status.name(),
                FileUtil.toField(verifiedBy),
                FileUtil.toField(remarks));
    }

    public static Payment fromFileString(String line) {
        String[] f = FileUtil.splitLine(line);
        if (f.length < 9) {
            throw new IllegalArgumentException("Expected 9 fields for Payment but found " + f.length);
        }
        String id = FileUtil.fromField(f[0]);
        String registrationId = FileUtil.fromField(f[1]);
        double amount;
        try {
            amount = Double.parseDouble(f[2].trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid payment amount: " + f[2]);
        }
        PaymentMethod method = Enum.valueOf(PaymentMethod.class, f[3].trim());
        String referenceNo = FileUtil.fromField(f[4]);
        LocalDate paymentDate = null;
        String dateText = FileUtil.fromField(f[5]);
        if (dateText != null) {
            try {
                paymentDate = LocalDate.parse(dateText, DateTimeUtil.DATE_FORMAT);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid payment date: " + f[5]);
            }
        }
        PaymentStatus status = Enum.valueOf(PaymentStatus.class, f[6].trim());
        String verifiedBy = FileUtil.fromField(f[7]);
        String remarks = FileUtil.fromField(f[8]);
        return new Payment(id, registrationId, amount, method, referenceNo, paymentDate, status, verifiedBy, remarks);
    }
}
