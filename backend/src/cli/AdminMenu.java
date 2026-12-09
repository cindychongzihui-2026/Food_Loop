package cli;
import java.util.Scanner;
import java.nio.file.*;
import model.User;
/** Administrator user management and report export. */
public class AdminMenu implements ConsoleMenu {
    private final ConsoleContext context;
    public AdminMenu(ConsoleContext context) { this.context=context; }
    /** List users, change account status and export reports. */
    public void show(Scanner s, User u) {
        if(u==null || !u.isActive() || !"ADMIN".equals(u.getRole())) return;
        while(true) {
            System.out.println("\n1. List users / search\n2. Activate user\n3. Deactivate user\n4. Generate and save report\n0. Back");
            try {
                int choice=ConsoleInput.readInt(s,"Choice: ");
                switch(choice) {
                    case 0: return;
                    case 1:
                        System.out.print("Search name, email or role (blank for all): ");
                        String q=s.nextLine().trim().toLowerCase(java.util.Locale.ROOT);
                        User[] users=context.userService.listUsers(u);
                        int active=0;
                        int number=0;
                        for(User x:users) {
                            if(x.isActive()) active++;
                            String line=x.getName()+" | "+x.getEmail()+" | "+x.getRole()+" | "+(x.isActive()?"ACTIVE":"INACTIVE");
                            if(line.toLowerCase(java.util.Locale.ROOT).contains(q)) System.out.println((++number)+". "+line);
                        }
                        System.out.println("Total: "+users.length+" Active: "+active+" Inactive: "+(users.length-active)); break;
                    case 2: case 3:
                        User[] targets=context.userService.listUsers(u);
                        for(int i=0;i<targets.length;i++) System.out.println((i+1)+". "+targets[i].getName()+" | "+targets[i].getEmail()+" | "+(targets[i].isActive()?"ACTIVE":"INACTIVE"));
                        int selected=ConsoleInput.readInt(s,"User number (0 to cancel): ");
                        if(selected==0) break;
                        if(selected<1||selected>targets.length) throw new IllegalArgumentException("Invalid number.");
                        String id=targets[selected-1].getUserId();
                        if(ConsoleInput.confirm(s,"Confirm status change?")) { context.userService.setActive(u,id,choice==2); System.out.println("Status updated."); } break;
                    case 4:
                        String report=context.reportService.generate(u);
                        Path path=Path.of("data","admin_report.txt"); Files.createDirectories(path.getParent()); Files.writeString(path,report); System.out.println(report+"\nSaved to "+path); break;
                    default: System.out.println("Invalid choice.");
                }
            } catch(Exception e) { System.out.println("Error: "+e.getMessage()); }
        }
    }
}
