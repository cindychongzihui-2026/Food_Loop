import model.Student;
import model.Notification;
import service.NotificationService;

public class NotificationSaveTest {

    public static void main(String[] args) throws Exception {

        NotificationService service = new NotificationService();

        service.load();

        Student alice = new Student(
                "U001",
                "Alice",
                "alice@example.com",
                "dummy",
                true,
                "S001"
        );

        service.add("U001", "Reservation successful.");
        service.add("U001", "Collection reminder.");
        service.add("U002", "Food ready for collection.");

        Notification[] list = service.listFor(alice);

        service.markRead(
                alice,
                list[list.length - 2].getNotificationId()
        );

        System.out.println("Notifications saved successfully.");

        for (int i = 0; i < list.length; i++) {

            System.out.println(
                    list[i].getMessage()
                    + " | Read: "
                    + list[i].isRead()
            );
        }
    }
}