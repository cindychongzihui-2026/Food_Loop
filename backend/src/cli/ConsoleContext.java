package cli;

import service.*;

/**
 * Initializes and shares existing FoodLoop services
 * across all console menus.
 */
public class ConsoleContext {

    public final UserService userService;
    public final FoodService foodService;
    public final FoodImageService foodImageService;
    public final NotificationService notificationService;
    public final ReservationService reservationService;
    public final OrderSeenService orderSeenService;
    public final ImpactService impactService;
    public final AIService aiService;
    public final ReportService reportService;
    public final ReportAnalyticsService reportAnalyticsService;

    /** Initializes shared services and loads persistent records. */
    public ConsoleContext() throws Exception {
        userService = new UserService();
        foodService = new FoodService();
        foodImageService = new FoodImageService();

        notificationService = new NotificationService();
        notificationService.load();

        reservationService = new ReservationService(
                foodService, notificationService);
        reservationService.load();
        reservationService.expireDue();

        orderSeenService = new OrderSeenService(reservationService);

        impactService = new ImpactService(reservationService);
        impactService.load();

        aiService = new AIService(impactService);
        reportService = new ReportService(impactService);
        reportAnalyticsService = new ReportAnalyticsService(
                reservationService, impactService);
    }
}
