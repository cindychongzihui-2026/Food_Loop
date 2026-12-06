import model.Student;
import model.Notification;
import service.NotificationService;
import exception.InvalidReservationException;

public class NotificationServiceTest {

    public static void main(String[] args) throws Exception {

        NotificationService service = new NotificationService();

        Student student1 = new Student(
                "U001", "Alice", "alice@example.com",
                "dummy", true, "S001"
        );

        Student student2 = new Student(
                "U002", "Bob", "bob@example.com",
                "dummy", true, "S002"
        );

        // Test 1: Add notifications
        service.add("U001", "Reservation successful.");
        service.add("U002", "Food ready for collection.");
        service.add("U001", "Collection reminder.");

        // Test 2: List notifications
        Notification[] result = service.listFor(student1);

        System.out.println("Alice's notifications: " + result.length);

        for (int i = 0; i < result.length; i++) {
            System.out.println(result[i].getMessage());
        }

        // Test 3: Mark notification as read
        System.out.println("Before: " + result[0].isRead());

        service.markRead(student1, result[0].getNotificationId());

        System.out.println("After: " + result[0].isRead());

        // Test 4: Unauthorized access
        try {
            service.markRead(student2, result[0].getNotificationId());
        } catch (InvalidReservationException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}