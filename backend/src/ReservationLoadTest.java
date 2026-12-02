import model.Reservation;
import service.ReservationService;

public class ReservationLoadTest {

    public static void main(String[] args) throws Exception {

        ReservationService service = new ReservationService();

        service.load();

        String[] ids = {"R001", "R002", "R003", "R004"};

        for (int i = 0; i < ids.length; i++) {

            Reservation r = service.findById(ids[i]);

            if (r != null) {

                System.out.println(
                        r.getReservationId() + " | "
                        + r.getStatus() + " | "
                        + r.getCollectedAt()
                );

            } else {

                System.out.println(ids[i] + " not found.");
            }
        }

        System.out.println("\nTotal collected reservations: "
                + service.listCollected().length);
    }
}