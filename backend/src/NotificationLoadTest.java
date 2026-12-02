import model.Student;
import model.Notification;
import service.NotificationService;

public class NotificationLoadTest {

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

        Notification[] list = service.listFor(alice);

        System.out.println("Notifications loaded: " + list.length);

        for (int i = 0; i < list.length; i++) {

            System.out.println(
                    list[i].getMessage()
                    + " | Read: "
                    + list[i].isRead()
            );
        }
    }
}