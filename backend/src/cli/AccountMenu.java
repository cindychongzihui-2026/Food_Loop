package cli;
import java.util.Scanner;
import model.*;
/** Profile and password management. */
public class AccountMenu implements ConsoleMenu {
    private final ConsoleContext context;
    public AccountMenu(ConsoleContext context) { this.context=context; }
    /** Display public account details and permitted updates. */
    public void show(Scanner s, User u) {
        if(u==null || !u.isActive()) return;
        while(true) {
            System.out.println("\n1. View profile\n2. Edit name\n3. Change password\n0. Back");
            try {
                switch(ConsoleInput.readInt(s,"Choice: ")) {
                    case 0: return;
                    case 1:
                        System.out.println(u.getUserId()+" | "+u.getName()+" | "+u.getEmail()+" | "+u.getRole());
                        if(u instanceof Student st) System.out.println(st.getMatricNo());
                        if(u instanceof Cafeteria c) System.out.println(c.getCafeteriaName()+" | "+c.getLocation());
                        break;
                    case 2: context.userService.updateProfile(u,AuthMenu.ask(s,"New name: ")); System.out.println("Profile updated."); break;
                    case 3: context.userService.changePassword(u,AuthMenu.ask(s,"Old password: "),AuthMenu.ask(s,"New password: ")); System.out.println("Password changed. Returning to main menu."); return;
                    default: System.out.println("Invalid choice.");
                }
            } catch(Exception e) { System.out.println("Error: "+e.getMessage()); }
        }
    }
}
