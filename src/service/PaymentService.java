package service;

import exception.AuthenticationException;
import exception.CEVMSException;
import exception.InvalidEventStateException;
import exception.ValidationException;
import model.Event;
import model.Payment;
import model.Registration;
import model.User;
import model.enums.PaymentMethod;
import model.enums.PaymentStatus;
import model.enums.RegistrationStatus;
import model.enums.Role;
import repository.EventRepository;
import repository.PaymentRepository;
import repository.RegistrationRepository;
import repository.UserRepository;
import util.SessionManager;
import util.Validator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Payment submission, verification and refund processing (full refund = set payment
 * status to REFUNDED; no separate refund entity/file).
 *
 */
public class PaymentService {

    public static final String[] PAYMENT_REVIEW_HEADERS = {
            "Payment ID", "Registration ID", "Event ID", "Event Title", "Participant",
            "Amount (RM)", "Method", "Reference No", "Payment Date", "Status", "Verified By", "Remarks"
    };

    public static final String[] REFUND_DUE_HEADERS = {
            "Payment ID", "Registration ID", "Event ID", "Event Title", "Participant",
            "Amount (RM)", "Reason", "Payment Date"
    };

    public static final String[] FEE_MANAGEMENT_HEADERS = {
            "Event ID", "Title", "Date", "Status", "Fee (RM)", "Registered", "Completed"
    };

    public static final String[] FINANCIAL_SUMMARY_HEADERS = {
            "Event ID", "Title", "Status", "Fee (RM)", "Registered",
            "Verified (RM)", "Pending (RM)", "Refunded (RM)", "Outstanding (RM)", "Net (RM)"
    };

    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          UserRepository userRepository,
                          EventRepository eventRepository,
                          RegistrationRepository registrationRepository) {
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
    }

    // ---------------------------------------------------------------------
    // Participant operations
    // ---------------------------------------------------------------------

    /**
     * submit a payment for a paid event registration.
     */
    public Payment submitPayment(String registrationId, double amount, PaymentMethod method, String referenceNo)
            throws CEVMSException {
        User user = SessionManager.requireRole(Role.PARTICIPANT);
        Validator.requireNonEmpty(registrationId, "Registration ID");
        if (method == null) {
            throw new ValidationException("Payment method is required.");
        }
        String cleanReference = Validator.requireText(referenceNo, "Reference number");

        Registration registration = registrationRepository.findById(registrationId);
        if (registration == null) {
            throw new ValidationException("Registration not found.");
        }
        if (!user.getId().equals(registration.getParticipantId())) {
            throw new AuthenticationException("You can only submit payment for your own registration.");
        }
        if (registration.getStatus() != RegistrationStatus.REGISTERED) {
            throw new InvalidEventStateException("Only REGISTERED registrations can make a payment.");
        }

        Event event = eventRepository.findById(registration.getEventId());
        if (event == null) {
            throw new ValidationException("The event for this registration was not found.");
        }
        if (event.isCancelled()) {
            throw new InvalidEventStateException("Cancelled events cannot accept payments.");
        }
        if (event.getFee() <= 0) {
            throw new ValidationException("Free events do not require payment.");
        }
        if (Math.abs(amount - event.getFee()) > 0.005) {
            throw new ValidationException("Payment amount must equal the event fee (RM "
                    + money(event.getFee()) + ").");
        }

        List<Payment> existing = paymentRepository.findByRegistrationId(registrationId);
        for (Payment payment : existing) {
            if (payment.getStatus() == PaymentStatus.PENDING || payment.getStatus() == PaymentStatus.VERIFIED) {
                throw new ValidationException("An active payment already exists for this registration.");
            }
            if (payment.getStatus() == PaymentStatus.REFUNDED) {
                throw new ValidationException("This registration's payment has already been refunded.");
            }
        }

        Payment payment = new Payment(
                paymentRepository.nextId(),
                registrationId,
                event.getFee(),
                method,
                cleanReference,
                LocalDate.now(),
                PaymentStatus.PENDING,
                null,
                null);
        paymentRepository.add(payment);
        return payment;
    }

    /**
     * payment status of a registration = status of its latest payment (null = no payment).
     * Accessible by the owning participant or a Finance Officer.
     */
    public PaymentStatus getPaymentStatus(String registrationId) throws CEVMSException {
        User user = SessionManager.requireLogin();
        Registration registration = registrationRepository.findById(registrationId);
        if (registration == null) {
            throw new ValidationException("Registration not found.");
        }
        if (user.getRole() == Role.PARTICIPANT && !user.getId().equals(registration.getParticipantId())) {
            throw new AuthenticationException("You can only view your own registration's payment status.");
        }
        Payment latest = paymentRepository.findLatestByRegistrationId(registrationId);
        return latest == null ? null : latest.getStatus();
    }

    public List<Payment> getPaymentsByRegistration(String registrationId) throws CEVMSException {
        User user = SessionManager.requireLogin();
        Registration registration = registrationRepository.findById(registrationId);
        if (registration == null) {
            throw new ValidationException("Registration not found.");
        }
        if (user.getRole() == Role.PARTICIPANT && !user.getId().equals(registration.getParticipantId())) {
            throw new AuthenticationException("You can only view your own registration's payments.");
        }
        return paymentRepository.findByRegistrationId(registrationId);
    }

    // ---------------------------------------------------------------------
    // Finance Officer operations
    // ---------------------------------------------------------------------

    /**
     * R6: Finance Officer verifies a PENDING payment.
     */
    public Payment verifyPayment(String paymentId, String remarks) throws CEVMSException {
        User finance = SessionManager.requireRole(Role.FINANCE_OFFICER);
        Payment payment = requirePayment(paymentId);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new InvalidEventStateException("Only PENDING payments can be verified.");
        }
        payment.setStatus(PaymentStatus.VERIFIED);
        payment.setVerifiedBy(finance.getId());
        String cleanRemarks = Validator.optionalText(remarks, "Remarks");
        payment.setRemarks(cleanRemarks == null ? "Payment verified" : cleanRemarks);
        paymentRepository.update(payment);
        return payment;
    }

    /**
     * R6: Finance Officer rejects a PENDING payment with a reason.
     */
    public Payment rejectPayment(String paymentId, String remarks) throws CEVMSException {
        User finance = SessionManager.requireRole(Role.FINANCE_OFFICER);
        Payment payment = requirePayment(paymentId);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new InvalidEventStateException("Only PENDING payments can be rejected.");
        }
        String cleanRemarks = Validator.requireText(remarks, "Rejection reason");
        payment.setStatus(PaymentStatus.REJECTED);
        payment.setVerifiedBy(finance.getId());
        payment.setRemarks(cleanRemarks);
        paymentRepository.update(payment);
        return payment;
    }

    /**
     * R7/D8: process a full refund for a VERIFIED payment whose registration is
     * WITHDRAWN or whose event is CANCELLED.
     */
    public Payment processRefund(String paymentId, String remarks) throws CEVMSException {
        User finance = SessionManager.requireRole(Role.FINANCE_OFFICER);
        Payment payment = requirePayment(paymentId);
        if (payment.getStatus() != PaymentStatus.VERIFIED) {
            throw new InvalidEventStateException("Only VERIFIED payments can be refunded.");
        }
        String reason = getRefundReason(payment);
        if (reason == null) {
            throw new InvalidEventStateException(
                    "Refund is not due: the registration is active and the event is not cancelled.");
        }
        String cleanRemarks = Validator.requireText(remarks, "Refund reason");
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setVerifiedBy(finance.getId());
        payment.setRemarks(cleanRemarks);
        paymentRepository.update(payment);
        return payment;
    }

    public List<String[]> getPaymentReviewRows() throws CEVMSException {
        return getPaymentReviewRows("ALL");
    }

    /**
     * Rows for PaymentReviewPanel. statusFilter = "ALL" or a PaymentStatus name.
     */
    public List<String[]> getPaymentReviewRows(String statusFilter) throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        PaymentStatus filter = null;
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            filter = PaymentStatus.valueOf(statusFilter.trim());
        }
        Map<String, Registration> registrations = loadRegistrationsMap();
        Map<String, Event> events = loadEventsMap();

        List<String[]> rows = new ArrayList<>();
        List<Payment> payments = paymentRepository.loadAll();
        payments.sort(Comparator.comparing(Payment::getId, Comparator.nullsFirst(Comparator.naturalOrder())));
        for (Payment payment : payments) {
            if (filter != null && payment.getStatus() != filter) {
                continue;
            }
            Registration registration = registrations.get(payment.getRegistrationId());
            String eventId = registration == null ? null : registration.getEventId();
            Event event = eventId == null ? null : events.get(eventId);
            rows.add(new String[]{
                    safe(payment.getId()),
                    safe(payment.getRegistrationId()),
                    safe(eventId),
                    safe(event == null ? null : event.getTitle()),
                    participantName(registration == null ? null : registration.getParticipantId()),
                    money(payment.getAmount()),
                    payment.getMethod() == null ? "" : payment.getMethod().getDisplayName(),
                    safe(payment.getReferenceNo()),
                    payment.getPaymentDate() == null ? "" : payment.getPaymentDate().toString(),
                    payment.getStatus() == null ? "" : payment.getStatus().name(),
                    userName(payment.getVerifiedBy()),
                    safe(payment.getRemarks())
            });
        }
        return rows;
    }

    /**
     * D8: rows of VERIFIED payments that are due for a full refund.
     */
    public List<String[]> getRefundDueRows() throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        Map<String, Registration> registrations = loadRegistrationsMap();
        Map<String, Event> events = loadEventsMap();

        List<String[]> rows = new ArrayList<>();
        List<Payment> payments = paymentRepository.loadAll();
        payments.sort(Comparator.comparing(Payment::getId, Comparator.nullsFirst(Comparator.naturalOrder())));
        for (Payment payment : payments) {
            String reason = getRefundReason(payment, registrations, events);
            if (reason == null) {
                continue;
            }
            Registration registration = registrations.get(payment.getRegistrationId());
            String eventId = registration == null ? null : registration.getEventId();
            Event event = eventId == null ? null : events.get(eventId);
            rows.add(new String[]{
                    safe(payment.getId()),
                    safe(payment.getRegistrationId()),
                    safe(eventId),
                    safe(event == null ? null : event.getTitle()),
                    participantName(registration == null ? null : registration.getParticipantId()),
                    money(payment.getAmount()),
                    reason,
                    payment.getPaymentDate() == null ? "" : payment.getPaymentDate().toString()
            });
        }
        return rows;
    }

    // ---------------------------------------------------------------------
    // Fee management (R12)
    // ---------------------------------------------------------------------

    public List<String[]> getFeeManagementRows() throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        Map<String, Event> events = loadEventsMap();
        Map<String, Registration> registrations = loadRegistrationsMap();

        List<String[]> rows = new ArrayList<>();
        for (Event event : events.values()) {
            long registered = registrations.values().stream()
                    .filter(r -> event.getId().equals(r.getEventId()) && r.getStatus() == RegistrationStatus.REGISTERED)
                    .count();
            rows.add(new String[]{
                    safe(event.getId()),
                    safe(event.getTitle()),
                    event.getDate() == null ? "" : event.getDate().toString(),
                    event.getStatus() == null ? "" : event.getStatus().name(),
                    money(event.getFee()),
                    String.valueOf(registered),
                    event.isCompleted() ? "YES" : "NO"
            });
        }
        return rows;
    }

    /**
     * R12: returns null when the fee is editable, otherwise the reason it is blocked.
     */
    public String getFeeEditBlockReason(String eventId) throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        Validator.requireNonEmpty(eventId, "Event ID");
        Event event = eventRepository.findById(eventId);
        if (event == null) {
            throw new ValidationException("Event not found.");
        }
        if (event.isCompleted()) {
            return "Event is completed; its fee cannot be changed.";
        }
        if (hasActivePayments(eventId)) {
            return "Event has PENDING or VERIFIED payments; its fee cannot be changed.";
        }
        return null;
    }

    /**
     * Finance may edit an event's fee only while the event is not COMPLETED and has
     * no PENDING or VERIFIED payments. Fee cannot be negative.
     */
    public void updateEventFee(String eventId, double newFee) throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        Validator.requireNonEmpty(eventId, "Event ID");
        if (Double.isNaN(newFee) || Double.isInfinite(newFee) || newFee < 0) {
            throw new ValidationException("Fee cannot be negative.");
        }
        String blockReason = getFeeEditBlockReason(eventId);
        if (blockReason != null) {
            throw new InvalidEventStateException(blockReason);
        }
        Event event = eventRepository.findById(eventId);
        event.setFee(newFee);
        eventRepository.update(event);
    }

    private boolean hasActivePayments(String eventId) throws CEVMSException {
        Set<String> eventRegistrationIds = new LinkedHashSet<>();
        for (Registration registration : registrationRepository.loadAll()) {
            if (eventId.equals(registration.getEventId())) {
                eventRegistrationIds.add(registration.getId());
            }
        }
        for (Payment payment : paymentRepository.loadAll()) {
            if (eventRegistrationIds.contains(payment.getRegistrationId())
                    && (payment.getStatus() == PaymentStatus.PENDING || payment.getStatus() == PaymentStatus.VERIFIED)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return null when the payment remarks are editable (PENDING), otherwise the reason.
     */
    public String getPaymentRemarksEditBlockReason(String paymentId) throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        Payment payment = requirePayment(paymentId);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return "Payment is already " + payment.getStatus().name() + "; remarks cannot be changed.";
        }
        return null;
    }

    /**
     * Finance Officer edits the remarks of a PENDING payment (before verify/reject).
     */
    public Payment updatePaymentRemarks(String paymentId, String remarks) throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        Payment payment = requirePayment(paymentId);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new InvalidEventStateException("Only PENDING payments can have remarks edited.");
        }
        String cleanRemarks = Validator.requireText(remarks, "Remarks");
        payment.setRemarks(cleanRemarks);
        paymentRepository.update(payment);
        return payment;
    }

    /**
     * Finance Officer reads a payment's current status (used by UI enable rules).
     */
    public PaymentStatus getPaymentStatusForFinance(String paymentId) throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        return requirePayment(paymentId).getStatus();
    }

    /**
     * Finance Officer reads the refund reason (D8) for a payment, or null if not due.
     */
    public String getRefundDueReason(String paymentId) throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        return getRefundReason(requirePayment(paymentId));
    }

    // ---------------------------------------------------------------------
    // Financial summary report
    // ---------------------------------------------------------------------

    /**
     * Event-wise payment, refund and outstanding balance summary.
     */
    public List<String[]> generateFinancialSummaryRows() throws CEVMSException {
        SessionManager.requireRole(Role.FINANCE_OFFICER);
        Map<String, Event> events = loadEventsMap();
        Map<String, Registration> registrations = loadRegistrationsMap();
        List<Payment> payments = paymentRepository.loadAll();

        double totalVerified = 0;
        double totalPending = 0;
        double totalRefunded = 0;
        double totalOutstanding = 0;
        int totalRegistered = 0;

        List<String[]> rows = new ArrayList<>();
        for (Event event : events.values()) {
            List<Registration> eventRegistrations = new ArrayList<>();
            Set<String> registrationIds = new LinkedHashSet<>();
            for (Registration registration : registrations.values()) {
                if (event.getId().equals(registration.getEventId())) {
                    eventRegistrations.add(registration);
                    registrationIds.add(registration.getId());
                }
            }

            List<Payment> eventPayments = new ArrayList<>();
            for (Payment payment : payments) {
                if (registrationIds.contains(payment.getRegistrationId())) {
                    eventPayments.add(payment);
                }
            }

            double verified = sumByStatus(eventPayments, PaymentStatus.VERIFIED);
            double pending = sumByStatus(eventPayments, PaymentStatus.PENDING);
            double refunded = sumByStatus(eventPayments, PaymentStatus.REFUNDED);

            int registeredCount = 0;
            double outstanding = 0;
            for (Registration registration : eventRegistrations) {
                if (registration.getStatus() != RegistrationStatus.REGISTERED) {
                    continue;
                }
                registeredCount++;
                if (event.isCancelled() || event.getFee() <= 0) {
                    continue;
                }
                Payment latest = latestPayment(eventPayments, registration.getId());
                if (latest == null || latest.getStatus() != PaymentStatus.VERIFIED) {
                    outstanding += event.getFee();
                }
            }

            double net = verified;
            totalVerified += verified;
            totalPending += pending;
            totalRefunded += refunded;
            totalOutstanding += outstanding;
            totalRegistered += registeredCount;

            rows.add(new String[]{
                    safe(event.getId()),
                    safe(event.getTitle()),
                    event.getStatus() == null ? "" : event.getStatus().name(),
                    money(event.getFee()),
                    String.valueOf(registeredCount),
                    money(verified),
                    money(pending),
                    money(refunded),
                    money(outstanding),
                    money(net)
            });
        }

        rows.add(new String[]{
                "TOTAL", "", "", "", String.valueOf(totalRegistered),
                money(totalVerified), money(totalPending), money(totalRefunded),
                money(totalOutstanding), money(totalVerified)
        });
        return rows;
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private Payment requirePayment(String paymentId) throws CEVMSException {
        Validator.requireNonEmpty(paymentId, "Payment ID");
        Payment payment = paymentRepository.findById(paymentId);
        if (payment == null) {
            throw new ValidationException("Payment not found: " + paymentId);
        }
        return payment;
    }

    private Map<String, Event> loadEventsMap() throws CEVMSException {
        Map<String, Event> map = new LinkedHashMap<>();
        for (Event event : eventRepository.loadAll()) {
            map.put(event.getId(), event);
        }
        return map;
    }

    private Map<String, Registration> loadRegistrationsMap() throws CEVMSException {
        Map<String, Registration> map = new LinkedHashMap<>();
        for (Registration registration : registrationRepository.loadAll()) {
            map.put(registration.getId(), registration);
        }
        return map;
    }

    private String getRefundReason(Payment payment) throws CEVMSException {
        return getRefundReason(payment, loadRegistrationsMap(), loadEventsMap());
    }

    private String getRefundReason(Payment payment,
                                   Map<String, Registration> registrations,
                                   Map<String, Event> events) {
        if (payment.getStatus() != PaymentStatus.VERIFIED) {
            return null;
        }
        Registration registration = registrations.get(payment.getRegistrationId());
        if (registration == null) {
            return null;
        }
        Event event = events.get(registration.getEventId());
        if (event != null && event.isCancelled()) {
            return "Event cancelled";
        }
        if (registration.isWithdrawn()) {
            return "Withdrawal";
        }
        return null;
    }

    private String participantName(String participantId) throws CEVMSException {
        return userName(participantId);
    }

    /**
     * Resolves a user ID to the user's name (falls back to the ID when not found).
     */
    private String userName(String userId) throws CEVMSException {
        if (userId == null) {
            return "";
        }
        User user = userRepository.findById(userId);
        return user == null ? userId : user.getName();
    }

    private static double sumByStatus(List<Payment> payments, PaymentStatus status) {
        double sum = 0;
        for (Payment payment : payments) {
            if (payment.getStatus() == status) {
                sum += payment.getAmount();
            }
        }
        return sum;
    }

    private static Payment latestPayment(List<Payment> payments, String registrationId) {
        Payment latest = null;
        for (Payment payment : payments) {
            if (!registrationId.equals(payment.getRegistrationId())) {
                continue;
            }
            if (latest == null) {
                latest = payment;
                continue;
            }
            LocalDate d1 = payment.getPaymentDate();
            LocalDate d2 = latest.getPaymentDate();
            int cmp = Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder()).compare(d1, d2);
            if (cmp > 0 || (cmp == 0 && payment.getId().compareTo(latest.getId()) > 0)) {
                latest = payment;
            }
        }
        return latest;
    }

    private static String money(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
