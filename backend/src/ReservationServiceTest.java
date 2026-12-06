import model.Student;
import model.Cafeteria;
import model.Reservation;
import service.ReservationService;
import exception.InvalidReservationException;
import service.NotificationService;
import service.FoodService;

public class ReservationServiceTest {

        public static void main(String[] args) throws Exception {

                NotificationService notificationService = new NotificationService();
                notificationService.load();

                FoodService foodService = new FoodService();

                ReservationService service = new ReservationService(foodService, notificationService);

                service.load();

                Student alice = new Student(
                                "U001",
                                "Alice",
                                "alice@example.com",
                                "dummy",
                                true,
                                "S001");

                Cafeteria cafe = new Cafeteria(
                                "C001",
                                "Cafe Owner",
                                "cafe@example.com",
                                "dummy",
                                true,
                                "Campus Cafe",
                                "UM");

                // Test 1: Find reservation
                System.out.println("TEST 1: Find Reservation");

                Reservation r = service.findById("R001");

                System.out.println(r.getReservationId());
                System.out.println(r.getStatus());

                // Test 2: Student reservations
                System.out.println("\nTEST 2: Student Reservations");

                Reservation[] studentList = service.listFor(alice);

                for (int i = 0; i < studentList.length; i++) {

                        System.out.println(
                                        studentList[i].getReservationId());
                }

                // Test 3: Cafeteria reservations
                System.out.println("\nTEST 3: Cafeteria Reservations");

                Reservation[] cafeList = service.listFor(cafe);

                for (int i = 0; i < cafeList.length; i++) {

                        System.out.println(
                                        cafeList[i].getReservationId());
                }

                // Test 4: Expired reservation
                System.out.println("\nTEST 4: Expiration");

                service.expireDue();

                System.out.println(
                                service.findById("R003").getStatus());

                // Test 5: Collection
                System.out.println("\nTEST 5: Collection");

                service.collect(cafe, "R001");

                System.out.println(
                                service.findById("R001").getStatus());

                // Test 6: Duplicate collection
                System.out.println("\nTEST 6: Duplicate Collection");

                try {

                        service.collect(cafe, "R001");

                } catch (InvalidReservationException e) {

                        System.out.println("Error: " + e.getMessage());
                }

                // Test 7: Collected reservations
                System.out.println("\nTEST 7: Collected Reservations");

                Reservation[] collected = service.listCollected();

                for (int i = 0; i < collected.length; i++) {

                        System.out.println(
                                        collected[i].getReservationId());
                }

                // Test 8: Save changes
                System.out.println("\nAutomatic save test completed.");
        }
}