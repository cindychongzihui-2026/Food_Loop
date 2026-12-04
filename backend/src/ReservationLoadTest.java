import model.Reservation;
import service.ReservationService;
import service.NotificationService;
import service.FoodService;

public class ReservationLoadTest {

    public static void main(String[] args) throws Exception {

        NotificationService notificationService = new NotificationService();
        notificationService.load();

        FoodService foodService = new FoodService();

        ReservationService service = new ReservationService(foodService, notificationService);

        service.load();

        String[] ids = { "R001", "R002", "R003", "R004" };

        for (int i = 0; i < ids.length; i++) {

            Reservation r = service.findById(ids[i]);

            if (r != null) {

                System.out.println(
                        r.getReservationId() + " | "
                                + r.getStatus() + " | "
                                + r.getCollectedAt());

            } else {

                System.out.println(ids[i] + " not found.");
            }
        }

        System.out.println("\nTotal collected reservations: "
                + service.listCollected().length);
    }
}