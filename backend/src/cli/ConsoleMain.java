package cli;
import java.util.Scanner;
import model.User;
/** Entry point for the FoodLoop console interface. */
public class ConsoleMain {
    /** Starts the interactive console application. */
    public static void main(String[] args) {
        try(Scanner s=new Scanner(System.in)) {
            ConsoleContext c=new ConsoleContext(); AuthMenu auth=new AuthMenu(c);
            while(true) {
                System.out.println("\nFOODLOOP\n1. Login\n2. Register student\n3. Register cafeteria\n0. Exit");
                switch(ConsoleInput.readInt(s,"Choice: ")) {
                    case 0: return;
                    case 1: User u=auth.login(s); if(u!=null) { try { dashboard(s,c,u); } finally { auth.logout(); } } break;
                    case 2: auth.register(s,true); break;
                    case 3: auth.register(s,false); break;
                    default: System.out.println("Invalid choice.");
                }
            }
        } catch(Exception e) { System.out.println("CLI error: "+e.getMessage()); }
    }
    /** Dispatch authenticated users to their permitted modules. */
    private static void dashboard(Scanner s,ConsoleContext c,User u) {
        boolean admin="ADMIN".equals(u.getRole());
        while(u.isActive()) {
            System.out.println("\nWelcome "+u.getName()+" ("+u.getRole()+")\n1. Food listings\n2. Reservations\n3. Notifications\n4. Account");
            if(admin) System.out.println("5. Admin management");
            System.out.println("6. Sustainability\n0. Logout");
            switch(ConsoleInput.readInt(s,"Choice: ")) {
                case 0: return;
                case 1: new FoodMenu(c).show(s,u); break;
                case 2: new ReservationMenu(c).show(s,u); break;
                case 3: new NotificationMenu(c).show(s,u); break;
                case 4: new AccountMenu(c).show(s,u); return;
                case 6: new SustainabilityMenu(c).show(s,u); break;
                case 5: if(admin) new AdminMenu(c).show(s,u); else System.out.println("Access denied."); break;
                default: System.out.println("Invalid choice.");
            }
        }
    }
}

