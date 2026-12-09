package cli;
import java.util.Scanner;
import model.User;
/** Authentication using the shared user service. */
public class AuthMenu {
    private final ConsoleContext context;
    private String token;
    public AuthMenu(ConsoleContext context) { this.context = context; }
    static String ask(Scanner s, String prompt) { return ConsoleInput.readNonEmptyString(s, prompt); }
    /** Authenticate and retain the session for logout. */
    public User login(Scanner s) {
        try {
            token = context.userService.login(ask(s,"Email: "), ask(s,"Password: "));
            return context.userService.authenticate(token);
        } catch (Exception e) { System.out.println("Login failed: " + e.getMessage()); return null; }
    }
    /** Register a student or cafeteria account. */
    public void register(Scanner s, boolean student) {
        try {
            String name=ask(s,"Name: "), email=ask(s,"Email: "), password=ask(s,"Password: ");
            User user = student ? context.userService.registerStudent(name,email,password,ask(s,"Matric number: ")) : context.userService.registerCafeteria(name,email,password,ask(s,"Cafeteria name: "),ask(s,"Location: "));
            System.out.println("Registration successful: " + user.getUserId());
        } catch(Exception e) { System.out.println("Error: " + e.getMessage()); }
    }
    /** End the current session. */
    public void logout() {
        if(token != null) try { context.userService.logout(token); } catch(Exception e) { System.out.println(e.getMessage()); } finally { token=null; }
    }
}
