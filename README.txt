CAMPUS EVENT AND VENUE MANAGEMENT SYSTEM (CEVMS)
================================================
Single reference document for running the project, the data file format,
and all business / design rules that the implementation must follow.

1. PROJECT STRUCTURE
--------------------
  src/        Java source code (packages: model, repository, service, exception, util, ui)
  data/       .txt data files with dummy test data (format described in section 4)
  compile_and_run.bat / compile_and_run.sh   Quick build and run scripts

  IMPORTANT
  Run the program with the PROJECT ROOT (the folder containing src/ and data/) as the
  working directory, otherwise the program cannot find the data/ folder.

1.1 WHAT EACH PART OF src/ IS FOR (READ THIS BEFORE WRITING ANY CODE)
----------------------------------------------------------------------
  The project is layered. UI calls service, service calls repository, repository reads/
  writes .txt files. Do NOT put business logic or file I/O inside UI classes.

  src/model/            Plain data entities (private fields, constructor, getters/setters),
                        each implements Storable (toFileString + static fromFileString).
                        One class per data file row. No business logic here.
  src/model/enums/      Fixed enum values allowed in the .txt files (Role, EventStatus,
                        PaymentStatus, PaymentMethod, Rating, etc.). Reading a file must
                        parse these enum names; never store free text instead.
  src/exception/        Custom checked exceptions (base CEVMSException + specific ones).
                        Services throw these for rule violations; UI catches and shows
                        the message. Do not replace them with generic Exception.
  src/repository/       Data access only. FileRepository<T> is the shared generic base
                        (load/save/add/update/delete/findById, missing file, bad line).
                        XxxRepository = file path + line parsing for one entity. No
                        business rules here.
  src/service/          Business rules from section 5 live here (R1-R16, D1-D13).
                        XxxService = operations for one domain. ServiceFactory creates
                        and shares all repositories/services (single wiring point).
                        Services must check the logged-in user's role via SessionManager.
  src/util/             Shared helpers used by everyone: DateTimeUtil (parse/format),
                        FileUtil (paths, missing file, atomic write, forbidden "|"),
                        IdGenerator (next prefixed ID), SessionManager
                        (current logged-in user), Validator (empty/email/number/etc).
  src/ui/common/        Shared Swing base: LoginFrame, RegisterFrame, BaseDashboard
                        (menu shell + logout), ProfilePanel, UIHelper (dialogs, styles),
                        ReportTablePanel (simple table), DetailTablePanel + DetailField
                        (table + details panel with editable/blocked fields).
  src/ui/manager/       Event Manager screens only.
  src/ui/organiser/     Event Organiser screens only.
  src/ui/participant/   Participant screens only.
  src/ui/venue/         Venue Officer screens only.
  src/ui/finance/       Finance Officer screens only.
  src/Main.java         Entry point: builds ServiceFactory, opens LoginFrame on the EDT.

  RULE: UI panels may ONLY call public service methods and display results/errors.
  They must not read/write .txt files, must not compute business rules themselves,
  and must not edit classes outside their own assigned files.

1.2 TEAM DIVISION OF WORK AND FILE OWNERSHIP
--------------------------------------------
  Every file has exactly ONE owner. If you need a change in someone else's file, ask
  the owner to make it; do not edit it yourself. This prevents git conflicts and
  duplicate/inconsistent code.

  KUN - Core/shared layer + Finance Officer
    Owner of all SHARED files (other members must NOT edit these, only call them):
      - src/util/* (all 5 util classes)
      - src/exception/* (all exception classes)
      - src/model/Storable.java
      - src/repository/FileRepository.java
      - src/Main.java
      - src/service/ServiceFactory.java
      - src/service/Reportable.java, src/service/ReportService.java
      - src/service/AuthService.java, src/repository/UserRepository.java
      - src/model/User.java, src/model/EventManager.java, src/model/EventOrganiser.java,
        src/model/Participant.java, src/model/VenueOfficer.java, src/model/FinanceOfficer.java
      - src/model/enums/Role.java
      - src/ui/common/* (LoginFrame, RegisterFrame, BaseDashboard, ProfilePanel,
        UIHelper, ReportTablePanel, DetailTablePanel, DetailField)
    Finance Officer domain:
      - src/model/Payment.java, src/model/enums/PaymentStatus.java,
        src/model/enums/PaymentMethod.java
      - src/repository/PaymentRepository.java
      - src/service/PaymentService.java
      - src/ui/finance/* and src/ui/finance/FinanceDashboard.java
      - data/payments.txt

  NAVIN & WEN - 2-person group: Event Manager + Event Organiser + Participant
    They own the Manager/Organiser/Participant domain files below. To avoid colliding
    with each other, they should agree an internal split before coding, e.g.:
      Navin: Event Manager files (UserService/CategoryService/Policy + manager UI)
      Wen  : Event Organiser + Participant files (Event/Registration/Attendance/
             Feedback/Announcement + organiser/participant UI)
    (Or swap; but each file must still have ONE owner inside the pair.)

    Manager domain:
      - src/model/EventCategory.java, src/model/Policy.java
      - src/repository/CategoryRepository.java, src/repository/PolicyRepository.java
      - src/service/CategoryService.java, src/service/UserService.java
      - src/ui/manager/* (ManagerDashboard, OrganiserAccountPanel, ProposalReviewPanel,
        CategoryPolicyPanel, EventSummaryPanel)
      - data/categories.txt, data/policies.txt

    Organiser + Participant domain:
      - src/model/Event.java, src/model/Announcement.java, src/model/Registration.java,
        src/model/Feedback.java, src/model/AttendanceRecord.java
      - src/model/enums/EventStatus.java, src/model/enums/RegistrationOpen.java,
        src/model/enums/RegistrationStatus.java, src/model/enums/AttendanceStatus.java,
        src/model/enums/Rating.java
      - src/repository/EventRepository.java, src/repository/AnnouncementRepository.java,
        src/repository/RegistrationRepository.java, src/repository/FeedbackRepository.java,
        src/repository/AttendanceRepository.java
      NOTE: Event.java, Registration.java, EventRepository.java and RegistrationRepository.java
      already contain a MINIMAL working implementation written by Kun (reads/writes the full
      data-file format and repo nextId()) because Finance needed them. The Organiser/
      Participant owner should EXTEND these files, not rewrite them. Keep these methods
      working because Finance's PaymentService calls them:
        EventRepository / RegistrationRepository: loadAll(), findById(id), update(item)
        Event: getId, getTitle, getDate, getFee, setFee, getStatus,
               isCancelled(), isCompleted(), fromFileString/toFileString
        Registration: getEventId, getParticipantId, getStatus, isWithdrawn,
               fromFileString/toFileString
      You may add more fields/methods, but keep the 13-column events and 5-column
      registrations file formats unchanged.
      - src/service/EventService.java, src/service/AnnouncementService.java,
        src/service/RegistrationService.java, src/service/FeedbackService.java,
        src/service/AttendanceService.java
      - src/ui/organiser/* and src/ui/participant/* (including both dashboards)
      - data/events.txt, data/registrations.txt, data/attendance.txt, data/feedback.txt,
        data/announcements.txt

  QI - Venue Officer
    Venue Officer domain:
      - src/model/Venue.java, src/model/VenueBooking.java
      - src/model/enums/VenueStatus.java, src/model/enums/BookingStatus.java
      - src/repository/VenueRepository.java, src/repository/VenueBookingRepository.java
      - src/service/VenueService.java
      - src/ui/venue/* (VenueOfficerDashboard, VenueManagementPanel, BookingRequestPanel,
        VenueSchedulePanel, UtilisationPanel)
      - data/venues.txt, data/venue_bookings.txt

  CROSS-DOMAIN RULES:
    - A role's UI may call services owned by other members (e.g. Manager's
      ProposalReviewPanel calls EventService.approveEvent()). Call the public method;
      do NOT edit that service file. If the method is missing or needs a new signature,
      ask the owner to add it.
    - All services/repositories are created once in ServiceFactory (Kun's file).
      When a new service is finished, tell Kun so Kun wires it in. Never edit
      ServiceFactory yourself.
    - Shared enum/model changes: ask the owner (e.g. EventStatus belongs to the
      Organiser group, VenueStatus to Qi, Payment enums to Kun).
    - Data files are owned in the same way (see lists above). Do not commit test-time
      changes to another person's .txt file.
    - Test your own files by compiling (compile_and_run.bat / javac). Do not leave
      compile errors for others.
    - The order of work: Kun finishes util + FileRepository + Storable + SessionManager
      + ServiceFactory skeleton + common UI first; then each owner implements their
      repository -> service -> UI.

1.3 SHARED LAYER API (already implemented - use it, do not rewrite it)
----------------------------------------------------------------------
  A) Repository: extend FileRepository<T> and configure it in the constructor:
       public EventRepository() {
           super("events.txt", Event::fromFileString, Event::toFileString, Event::getId);
       }
     Ready methods (all throw DataAccessException):
       loadAll(), saveAll(List<T>), findById(id), existsById(id), findBy(predicate),
       add(item), update(item), delete(id), findAllIds(), nextId(prefix)
       (nextId(prefix) reads the file IDs and returns the next ID, e.g. E013).
     Tip: a concrete repository can add a no-arg nextId(), e.g.
       public String nextId() { return nextId(IdGenerator.PREFIX_EVENT); }
     Missing file = empty list; malformed line = DataAccessException; each change saves
     to the .txt file immediately using FileUtil.writeLines (atomic temp + replace).
     Entity classes implement model.Storable (getId(), toFileString()) and provide
     static X fromFileString(String line); use FileUtil.splitLine, FileUtil.toField,
     FileUtil.fromField for "|" fields and "-" nulls.

  B) Services: ServiceFactory.getInstance().getXxxService() / getXxxRepository().
     Current ServiceFactory wiring:
       AuthService(userRepository)
       PaymentService(paymentRepository, userRepository, eventRepository, registrationRepository)
       ReportService(paymentService)
       other services are still no-arg stubs until their owner implements them.
     Services must throw the existing exception classes (CEVMSException subclasses);
     use SessionManager.requireLogin()/requireRole(...) for role checks.
     Other services are still no-arg stubs.

  C) util helpers:
       DateTimeUtil : parseDate, parseTime, parseDateTime, formatDate, formatTime,
                      today(), isPast, isPastDate, daysBetween, isBeforeDeadline
       Validator    : requireNonEmpty, requireText (also rejects "|" and line breaks),
                      optionalText, requireEmail, parseInt, parseAmount, requireRating
       IdGenerator  : nextId(prefix, ids); PREFIX_* constants
       SessionManager: getCurrentUser, setCurrentUser, logout, isLoggedIn,
                      requireLogin, requireRole
       FileUtil     : dataPath, readLines, writeLines, splitLine, toField, fromField

  C2) Finance API (PaymentService, implemented by Kun):
       - Participant side (for PaymentSubmitPanel / MyRegistrationsPanel):
           submitPayment(registrationId, amount, PaymentMethod, referenceNo)
           getPaymentStatus(registrationId)  -> latest PaymentStatus or null (D7)
           getPaymentsByRegistration(registrationId)
         Rules enforced: R5 (free events rejected), R6 (amount must equal fee, no second
         active payment), ownership + participant role checks.
       - Finance Officer side (UI already implemented in src/ui/finance/*):
           verifyPayment(paymentId, remarks), rejectPayment(paymentId, reason),
           getPaymentReviewRows(filter), getRefundDueRows(),
           processRefund(paymentId, reason), getFeeManagementRows(),
           updateEventFee(eventId, newFee), generateFinancialSummaryRows(),
           getFeeEditBlockReason(eventId), getPaymentRemarksEditBlockReason(paymentId),
           updatePaymentRemarks(paymentId, remarks), getPaymentStatusForFinance(paymentId),
           getRefundDueReason(paymentId)
         ReportService implements Reportable using PaymentService.generateFinancialSummaryRows().
       - PaymentService reads events/registrations through EventRepository and
         RegistrationRepository (EventRepository and RegistrationRepository now configured;
         other members may add more methods to them as needed).

  D) UI shared components:
       UIHelper         : PRIMARY/BACKGROUND/DANGER colours, fonts, createButton,
                          createPrimaryButton, styleTable, showInfo/showWarning/
                          showError/confirm, styleCard
       BaseDashboard    : abstract JFrame shell; Home + My Profile tabs + logout button
                          are added automatically. Subclass dashboards call
                          addTab("Title", new XxxPanel()) in their constructor.
       LoginFrame       : login form; opens the dashboard matching the user's role.
       RegisterFrame    : participant self-registration.
       ProfilePanel     : shared profile + change password panel (no-arg constructor).
       ReportTablePanel : table with setData(List<String[]>), setRows(List<Object[]>),
                          addRow, clear, getTable, getSelectedRowIndex,
                          getSelectedValue(column).
       DetailField      : field shown in the details panel:
                            DetailField.readOnly(key, label, value)
                            DetailField.editable(key, label, value)
                            DetailField.blocked(key, label, value, reason)
       DetailTablePanel : shared table + right-side details panel (use this for list
                          screens instead of a bare ReportTablePanel):
                            new DetailTablePanel(title, columns, rowLoader)
                            new DetailTablePanel(title, columns, filterOptions, filterLabel, rowLoader)
                            rowLoader = filter -> service rows (String[][])
                            setDetailLoader(rowId -> List<DetailField>)
                            setSaveHandler((rowId, changedValues) -> service update)
                            addDetailAction(label, enabledRule, (rowId) -> action)
                            refreshData(), getSelectedRowId(), getDetailValue(key)
                          Behaviour:
                            * click a row -> details open on the right
                            * editable field: Edit button turns value into text field
                            * blocked field: dimmed Edit button, click shows the reason
                            * Update button is enabled only when a field changed
                            * closing/switching/filtering with unsaved changes asks to confirm
                            * Refresh button (and optional filter combo) are built into the panel
                          Example (Finance): src/ui/finance/FeeManagementPanel.java

1.4 CURRENT IMPLEMENTATION STATUS (updated by Kun)
--------------------------------------------------
  DONE (shared layer by Kun - use it, do not rewrite):
    - src/util/*, src/exception/*, Storable, FileRepository, UserRepository, User + 5 roles
    - AuthService, LoginFrame, RegisterFrame, BaseDashboard, ProfilePanel, UIHelper,
      ReportTablePanel, DetailField, DetailTablePanel, Main.java
    - Reportable interface (getReportTitle, getColumnHeaders, generateRows)
  DONE (Finance domain by Kun):
    - Payment, PaymentStatus, PaymentMethod, PaymentRepository, PaymentService,
      src/ui/finance/* (FinanceDashboard + 4 panels), ReportService (financial summary)
    - Minimal Event, Registration, EventRepository, RegistrationRepository (see 1.2 NOTE)
  PENDING (not implemented yet - owners must implement):
    - Navin: EventCategory, Policy, CategoryRepository, PolicyRepository,
      CategoryService, UserService, src/ui/manager/* (ManagerDashboard)
    - Wen/Navin: Announcement, Feedback, AttendanceRecord, their repositories,
      EventService, RegistrationService, FeedbackService, AnnouncementService,
      AttendanceService, src/ui/organiser/*, src/ui/participant/*
    - Qi: Venue, VenueBooking, VenueStatus, BookingStatus, VenueRepository,
      VenueBookingRepository, VenueService, src/ui/venue/*
  ALREADY IMPLEMENTED BUT MUST BE USED BY OTHERS:
    - Participant UI: PaymentService.submitPayment / getPaymentStatus /
      getPaymentsByRegistration (see 1.3 C2)
    - Manager/Venue/Organiser UI that shows payment status: use
      PaymentService.getPaymentStatus(registrationId) or read PaymentRepository
    - Finance dashboard expects Event/Registration data from EventRepository and
      RegistrationRepository (do not change their file format).

2. HOW TO RUN
-------------
  Command line (JDK 17 or newer):
    Windows  : compile_and_run.bat
    Mac/Linux: ./compile_and_run.sh

  NetBeans / Eclipse / IntelliJ / VS Code:
    1. Create or open a Java project using this folder.
    2. Mark src/ as the source folder.
    3. Set the working directory to the project root.
    4. Run Main.java.

3. DEFAULT TEST ACCOUNTS (email / password)
-------------------------------------------
  Event Manager    amirah@cevms.edu   / manager123
  Event Organiser  daniel@cevms.edu   / organiser123   (U002)
  Event Organiser  priya@cevms.edu    / organiser123   (U003)
  Venue Officer    hafiz@cevms.edu    / venue123
  Finance Officer  meiling@cevms.edu  / finance123
  Participant      aisyah@student.edu / part123       (U006 to U015 use the same password)

4. DATA FILE FORMAT
-------------------
  - One record per line, fields separated by |
  - "-" means no value (null placeholder).
  - Dates: yyyy-MM-dd     Times: HH:mm (24h)
  - Multi-value fields use ; (e.g. venue facilities)
  - Text fields must NOT contain | (or line breaks). Validator / UI must reject such input
    before saving; FileUtil must not write it.
  - Missing data file: treated as empty and created on first save.
  - Malformed line: reported via DataAccessException (do not silently corrupt data).
  - Save the file after every successful add/update/delete so data survives restart;
    prefer atomic write (write temp file, then replace) to avoid partial writes.
  - Policies:
    * The policy key set is FIXED (P001-P004 in policies.txt). Users/UI must NOT add,
      delete or rename policy keys. Only the VALUE (and optionally description) may be
      edited, and only by the Event Manager (CategoryPolicyPanel).
    * Every value must be validated against its key format before saving:
      P001, P002, P003 = positive integer; P004 = FULL.
    * System logic MUST follow the values in policies.txt at runtime (read through
      PolicyService, never hardcode 1/3/100/FULL in services):
        P001 -> registration deadline check in RegistrationService
        P002 -> withdrawal deadline / full-refund eligibility check
        P003 -> default event capacity when none is specified
        P004 -> refund rule when an event is cancelled
    * If a new policy key is ever needed, add it to this README AND implement its
      reading logic in the service layer; a new key alone has no effect.
  - IDs: prefix + 3-digit zero-padded number (e.g. E001, U001, R001). The next ID is
    max existing number for that prefix + 1 (never count lines / never reuse IDs).

  COLUMN ORDER
  users:          id|role|name|email|password|phone
  categories:     id|name|description|maxCapacity
  policies:       id|key|value|description
  venues:         id|name|capacity|location|facilities|status
  events:         id|title|description|categoryId|date|start|end|fee|capacity|organiserId|eventStatus|remarks|registrationOpen
  venue_bookings: id|eventId|venueId|status|remarks
  registrations:  id|eventId|participantId|regDate|regStatus
  payments:       id|registrationId|amount|method|referenceNo|paymentDate|status|verifiedBy|remarks
  attendance:     id|registrationId|status|recordedDate
  feedback:       id|registrationId|rating|comment|submittedDate
  announcements:  id|eventId|title|message|postedDate

  ENUM VALUES (the only values allowed inside the files)
  - Role:               EVENT_MANAGER, EVENT_ORGANISER, PARTICIPANT, VENUE_OFFICER, FINANCE_OFFICER
  - EventStatus:        DRAFT, SUBMITTED, APPROVED, REJECTED, CANCELLED
  - registrationOpen:   OPEN, CLOSED
  - VenueStatus:        ACTIVE, INACTIVE
  - BookingStatus:      PENDING, CONFIRMED, REJECTED
  - RegistrationStatus: REGISTERED, WITHDRAWN
  - PaymentStatus:      PENDING, VERIFIED, REJECTED, REFUNDED
  - PaymentMethod:      ONLINE_BANKING, CREDIT_CARD, E_WALLET
  - Rating (feedback):  ONE, TWO, THREE, FOUR, FIVE  (numeric value 1..5 via Rating.getValue())
  - AttendanceStatus:   PRESENT, ABSENT

5. BUSINESS RULES AND DERIVED VALUES
------------------------------------
  These values are DERIVED (never stored, compute them whenever needed):

  (D1)  Venue of an event = venueId of that event's CONFIRMED venue_booking record
        (one event has at most one CONFIRMED booking). No CONFIRMED booking = no venue yet.
  (D2)  Date/time of a booking = date/start/end of its event (look up by eventId).
  (D3)  Booking requester = organiserId of its event.
  (D4)  Occupied venue slot = CONFIRMED booking whose event is NOT CANCELLED.
        This is a query-time filter only. Do NOT change the booking record when an event
        is cancelled: its booking stays CONFIRMED in the file (see B005 / E007) and is
        simply ignored when checking venue conflicts, schedules and utilisation.
  (D5)  Event is COMPLETED = stored status APPROVED and event end date/time is in the past.
        Nobody has to "mark" an event completed (see E008, E009).
  (D6)  Registration is effectively cancelled = its event status is CANCELLED.
        No need to update each registration (see R013, R014).
  (D7)  Registration payment status = status of the payment record for that registration. 
        No payment record on a fee > 0 event = unpaid. 
        Free events (fee = 0) never have payments and are not "outstanding". (Program shudnt allow user to pay for fee = 0 event)
  (D8)  Refund due = (registration WITHDRAWN or its event CANCELLED) AND payment status
        is VERIFIED.
        REFUND DUE EXPLAINED:
        - When a VERIFIED payment's event is cancelled, the payment stays VERIFIED
          (do NOT auto-change it to REFUNDED and do NOT reuse PENDING). The combination
          payment.status = VERIFIED + event.status = CANCELLED is valid and immediately
          makes the record "refund due" by D8. Finance sees it in RefundPanel and, when
          processing, changes payment.status to REFUNDED (remarks = reason). Cancellation
          refunds are full refunds regardless of the withdrawal deadline (P004).
        - The registration stays REGISTERED (D6: effectively cancelled with its event);
          no bulk update to registrations. The venue booking stays CONFIRMED (D4: ignored
          for conflicts/schedules/utilisation while the event is CANCELLED).
        - If the payment was PENDING when the event was cancelled, it is NOT refund due:
          Finance may reject it (REJECTED, reason = event cancelled) or leave it, but
          must NOT verify it. REJECTED / already REFUNDED payments need no action.
  (D9)  Attendance / feedback event and participant = via registrationId -> registration.
  (D10) Attendance recorder and announcement author = organiserId of the event.
  (D11) Registered count for capacity = registrations with regStatus REGISTERED for that event.
  (D12) Feedback eligibility = registration has an attendance record with status PRESENT.
  (D13) Policies dosnt link to any table, all of those policies will auto apply to the system.

  Registration and event rules:

  (R1)  A participant can register ONLY when ALL are true:
        - event status is APPROVED,
        - the event has a CONFIRMED venue booking (venue confirmation is required before
          registration can open),
        - event registrationOpen == OPEN,
        - current date is before the registration deadline (policy P001: registration closes
          N days before the event),
        - registered count (D11) < event capacity (capacity defaults to the category
          default or policy P003 if none is specified).
        Otherwise throw InvalidEventStateException / CapacityFullException.
  (R2)  No duplicate registration: at most one registration record per (eventId, participantId).
        A WITHDRAWN record may be reactivated to REGISTERED (same record, same id) if R1
        still holds; never create a second record. Throw DuplicateRegistrationException.
  (R3)  Cancelled or rejected events cannot accept new registrations (checked by event status).
  (R4)  Withdraw: allowed until the withdrawal deadline (policy P002: N days before event).
        Withdrawal sets regStatus = WITHDRAWN. Withdrawal after the deadline is rejected
        (InvalidEventStateException).
  (R5)  Free events: if event fee = 0, no payment may be submitted for its registrations.
        Must be blocked in BOTH the UI (hide/disable payment submission) and the service
        layer (ValidationException). There is no outstanding balance for free events.
  (R6)  Paid events: payment amount must equal the event fee. A rejected payment does not
        block the participant from submitting a new payment record (old record is kept).
        Payment submission allowed only while registration status is REGISTERED and the
        event is not CANCELLED.
  (R7)  Refunds: every refund is a FULL refund; there is no Refund entity and no refunds.txt.
        Recording a refund = Finance Officer sets payment.status = REFUNDED (verifiedBy =
        Finance Officer id, remarks = reason). Refund is due when D8 is true:
        - withdrawal (within deadline) with a VERIFIED payment -> full refund (P002);
        - event CANCELLED with a VERIFIED payment -> full refund regardless of deadline (P004).
        A VERIFIED payment whose event is later cancelled stays VERIFIED until Finance
        processes the refund; do not auto-change it and do not use PENDING.
        A PENDING payment on a cancelled event is not refund due (reject it, never verify).
  (R8)  Event Manager approval/rejection: only SUBMITTED events can be approved/rejected;
        remarks required when rejecting; approval does not automatically open registration.
        Registration can only be opened by the organiser after approval AND a CONFIRMED
        venue booking, and a rejected/cancelled event can never be reopened.
  (R9)  Venue overlap: two bookings conflict when same venueId, same event date and the
        time intervals overlap: start1 < end2 AND start2 < end1. Only CONFIRMED bookings
        of non-cancelled events (D4) occupy a slot. Check on creating a booking request
        AND re-check when the Venue Officer approves; reject conflicts with
        VenueConflictException. A PENDING request may exist next to a conflicting CONFIRMED
        booking in the sample data (B009/E012 vs B001/E001) deliberately as a test case:
        approving it must fail. Venue must be ACTIVE to be booked.
  (R10) Attendance: only the organiser of that event may record attendance, only for
        REGISTERED registrations of that event, one record per registration (editing the
        existing record overwrites status/date, does not create a duplicate).
  (R11) Feedback: one feedback per registration; only if attendance is PRESENT (D12);
        rating must be a model.enums.Rating value (ONE..FIVE, numeric 1..5);
        submitting a second feedback for the same registration is rejected.
  (R12) Finance may edit an event's fee only while the event is not COMPLETED (D5) and
        has no PENDING or VERIFIED payments. Fee cannot become negative.
  (R13) Role-based access: each role may only use its own dashboard/panels, AND service
        methods must verify the role of the current logged-in user (SessionManager):
        Manager = accounts/categories/policies/event approval; Organiser = own proposals,
        venue requests, registration open/close, attendance, announcements, own feedback;
        Participant = own profile/registrations/payments(non-free)/feedback; Venue Officer =
        venues/bookings/schedules/utilisation; Finance Officer = fees/payment verification/
        refunds/financial summaries.
  (R14) Password: passwords are stored and compared as plain text in users.txt
        (no password hashing in this project).
  (R15) Owner checks: an organiser can only edit/view their own events; a participant can
        only view/withdraw their own registrations; announcements authored by the event's
        organiser and visible to participants of that event.
  (R16) Policies: the policy key set is fixed (no user may add/delete/rename keys).
        Only the Event Manager may edit policy values, and the system logic must use the
        current values in policies.txt at runtime (see section 4 "Policies").

6. SAMPLE DATA NOTES (useful for testing)
-----------------------------------------
  - E001 (APPROVED, CONFIRMED V002, OPEN, 4/40 registered)  -> normal registration test.
  - E004 (capacity 3, R007-R009 registered, R010 withdrawn) -> full capacity test.
  - E007 (CANCELLED) with R013/R014 still REGISTERED        -> D6; PY009 REFUNDED,
    PY010 (R014) still VERIFIED                               -> D8 refund due test.
  - B009 (E012 -> V002, PENDING) overlaps B001 (E001 -> V002, CONFIRMED) -> R9 test case.
  - E011/E012: APPROVED but booking PENDING, registration CLOSED -> venue confirmation gate.
  - E005 SUBMITTED, E006 REJECTED, E010 DRAFT                -> approval state tests.
  - E002/E008/E009 fee = 0 with registrations and no payments -> R5 free event tests.
  - R004 payment PY003 REJECTED                              -> R6 resubmission test.
  - F001-F004 all belong to PRESENT registrations            -> D12 feedback tests.
  - Payments method column uses PaymentMethod enum names; feedback rating uses Rating
    enum names. UI should display PaymentMethod.getDisplayName() / Rating.toString().
