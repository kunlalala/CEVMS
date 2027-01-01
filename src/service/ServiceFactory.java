package service;

import repository.AnnouncementRepository;
import repository.AttendanceRepository;
import repository.CategoryRepository;
import repository.EventRepository;
import repository.FeedbackRepository;
import repository.PaymentRepository;
import repository.PolicyRepository;
import repository.RegistrationRepository;
import repository.UserRepository;
import repository.VenueBookingRepository;
import repository.VenueRepository;

/**
 * Creates and shares one instance of every repository and service.
 * Connect each service to related repository, Singleton class only create once.
 * This is the single wiring point of the application.
 */
public class ServiceFactory {

    private static ServiceFactory instance; // this attribute belongs to this class (not single object)

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final VenueBookingRepository venueBookingRepository;
    private final RegistrationRepository registrationRepository;
    private final PaymentRepository paymentRepository;
    private final AttendanceRepository attendanceRepository;
    private final FeedbackRepository feedbackRepository;
    private final AnnouncementRepository announcementRepository;
    private final CategoryRepository categoryRepository;
    private final PolicyRepository policyRepository;

    private final AuthService authService;
    private final EventService eventService;
    private final VenueService venueService;
    private final RegistrationService registrationService;
    private final PaymentService paymentService;
    private final AttendanceService attendanceService;
    private final FeedbackService feedbackService;
    private final AnnouncementService announcementService;
    private final CategoryService categoryService;
    private final UserService userService;
    private final ReportService reportService;

    private ServiceFactory() {
        userRepository = new UserRepository();
        eventRepository = new EventRepository();
        venueRepository = new VenueRepository();
        venueBookingRepository = new VenueBookingRepository();
        registrationRepository = new RegistrationRepository();
        paymentRepository = new PaymentRepository();
        attendanceRepository = new AttendanceRepository();
        feedbackRepository = new FeedbackRepository();
        announcementRepository = new AnnouncementRepository();
        categoryRepository = new CategoryRepository();
        policyRepository = new PolicyRepository();

        authService = new AuthService(userRepository);
        eventService = new EventService(eventRepository);
        venueService = new VenueService();
        registrationService = new RegistrationService(registrationRepository, eventRepository, venueBookingRepository, policyRepository);
        paymentService = new PaymentService(paymentRepository, userRepository, eventRepository, registrationRepository);
        attendanceService = new AttendanceService(attendanceRepository, registrationRepository, eventRepository);
        feedbackService = new FeedbackService(feedbackRepository, registrationRepository, attendanceRepository, eventRepository);
        announcementService = new AnnouncementService(announcementRepository, eventRepository);
        categoryService = new CategoryService();
        userService = new UserService();
        reportService = new ReportService(paymentService);
    }

    // Sync method, only one thread can enter each times (safety)
    public static synchronized ServiceFactory getInstance() {
        if (instance == null) {
            instance = new ServiceFactory();
        }
        return instance;
    }

    // Repositories
    public UserRepository getUserRepository() {
        return userRepository;
    }

    public EventRepository getEventRepository() {
        return eventRepository;
    }

    public VenueRepository getVenueRepository() {
        return venueRepository;
    }

    public VenueBookingRepository getVenueBookingRepository() {
        return venueBookingRepository;
    }

    public RegistrationRepository getRegistrationRepository() {
        return registrationRepository;
    }

    public PaymentRepository getPaymentRepository() {
        return paymentRepository;
    }

    public AttendanceRepository getAttendanceRepository() {
        return attendanceRepository;
    }

    public FeedbackRepository getFeedbackRepository() {
        return feedbackRepository;
    }

    public AnnouncementRepository getAnnouncementRepository() {
        return announcementRepository;
    }

    public CategoryRepository getCategoryRepository() {
        return categoryRepository;
    }

    public PolicyRepository getPolicyRepository() {
        return policyRepository;
    }

    // Services
    public AuthService getAuthService() {
        return authService;
    }

    public EventService getEventService() {
        return eventService;
    }

    public VenueService getVenueService() {
        return venueService;
    }

    public RegistrationService getRegistrationService() {
        return registrationService;
    }

    public PaymentService getPaymentService() {
        return paymentService;
    }

    public AttendanceService getAttendanceService() {
        return attendanceService;
    }

    public FeedbackService getFeedbackService() {
        return feedbackService;
    }

    public AnnouncementService getAnnouncementService() {
        return announcementService;
    }

    public CategoryService getCategoryService() {
        return categoryService;
    }

    public UserService getUserService() {
        return userService;
    }

    public ReportService getReportService() {
        return reportService;
    }
}
