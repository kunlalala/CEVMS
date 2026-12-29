package repository;

import exception.DataAccessException;
import model.Payment;
import util.IdGenerator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Repository for Payment records (data/payments.txt).
 */
public class PaymentRepository extends FileRepository<Payment> {

    public PaymentRepository() {
        super("payments.txt", Payment::fromFileString, Payment::toFileString, Payment::getId);
    }

    public String nextId() throws DataAccessException {
        return nextId(IdGenerator.PREFIX_PAYMENT);
    }

    public List<Payment> findByRegistrationId(String registrationId) throws DataAccessException {
        List<Payment> result = new ArrayList<>();
        if (registrationId == null) {
            return result;
        }
        for (Payment payment : loadAll()) {
            if (registrationId.equals(payment.getRegistrationId())) {
                result.add(payment);
            }
        }
        return result;
    }

    /**
     * Latest payment for a registration: by paymentDate, tie-break by id.
     */
    public Payment findLatestByRegistrationId(String registrationId) throws DataAccessException {
        List<Payment> payments = findByRegistrationId(registrationId);
        if (payments.isEmpty()) {
            return null;
        }
        return payments.stream()
                .max(Comparator
                        .comparing(Payment::getPaymentDate, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(Payment::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                .orElse(null);
    }
}
