package cli;
import java.util.Scanner;
import java.time.LocalDate;
import java.nio.file.*;
import model.*;
import service.WasteHistoryService;
import exception.AIServiceException;
/** Role-aware sustainability console using shared backend services. */
public class SustainabilityMenu implements ConsoleMenu {
    private final ConsoleContext c;
    public SustainabilityMenu(ConsoleContext context) { c=context; }
    /** Displays sustainability operations according to user permissions. */
    @Override public void show(Scanner s, User u) {
        if(u==null || !u.isActive()) return;
        boolean cafe="CAFETERIA".equals(u.getRole()), staff=cafe||"ADMIN".equals(u.getRole());
        while(true) {
            System.out.println("\nSUSTAINABILITY\n1. Impact summary");
            if(staff) System.out.println("2. Waste history\n3. Analytics\n4. Export report");
            if(cafe) System.out.println("5. Record waste\n6. AI waste advisor");
            System.out.println("0. Back");
            int n=ConsoleInput.readInt(s,"Choice: ");
            try {
                switch(n) {
                    case 0: return;
                    case 1: var impact=c.impactService.calculateImpact(u); System.out.printf("Meals rescued: %d%nMoney saved: RM %.2f%n",impact.getMealsRescued(),impact.getMoneySavedCents()/100.0); if(staff) System.out.printf("Recorded waste: %.2f kg%n",impact.getRecordedWasteKg()); break;
                    case 2: if(!staff) throw new SecurityException("Access denied."); history(s,u); break;
                    case 3: if(!staff) throw new SecurityException("Access denied."); analytics(s,u); break;
                    case 4: if(!staff) throw new SecurityException("Access denied."); String report=c.reportService.generate(u); Files.createDirectories(Path.of("reports")); Path path=Path.of("reports","sustainability-"+java.util.UUID.randomUUID()+".txt"); Files.writeString(path,report); System.out.println(report+"Saved to "+path); break;
                    case 5: if(!cafe) throw new SecurityException("Access denied."); record(s,u); break;
                    case 6: if(!cafe) throw new SecurityException("Access denied."); System.out.println(c.aiService.advise(u)); break;
                    default: System.out.println("Invalid choice.");
                }
            } catch(AIServiceException e) { System.out.println("AI unavailable: "+e.getMessage()+" Review your waste records and adjust preparation quantities where appropriate."); }
            catch(Exception e) { System.out.println("Unable to complete: "+e.getMessage()); }
        }
    }
    /** Collects waste information and saves a validated record. */
    private void record(Scanner s,User u) throws Exception {
        LocalDate date=LocalDate.parse(ConsoleInput.readNonEmptyString(s,"Date (YYYY-MM-DD): "));
        String category=ConsoleInput.readNonEmptyString(s,"Food category: ");
        int portions=ConsoleInput.readInt(s,"Leftover portions: ");
        double kg=ConsoleInput.readDouble(s,"Waste kg: ");
        String reason=ConsoleInput.readNonEmptyString(s,"Reason: ");
        if(ConsoleInput.confirm(s,"Save waste record?")) { c.impactService.recordWaste(u,new WasteRecord("","",date,category,portions,kg,reason)); System.out.println("Waste record saved."); }
    }
    /** Displays accessible waste records. */
    private void history(Scanner s,User u) {
        System.out.print("Search (Enter for all): "); String query=s.nextLine();
        var overview=new WasteHistoryService().generate(c.impactService.listWaste(u),query,"ALL");
        System.out.printf("Total records: %d | Portions: %d | Waste: %.2f kg%n",overview.totalRecords(),overview.totalPortions(),overview.totalWasteKg());
        int i=1; for(WasteRecord r:overview.records()) System.out.printf("%d. %s | %s | %d portions | %.2f kg | %s%n",i++,r.getDate(),r.getFoodCategory(),r.getLeftoverQuantity(),r.getWasteKg(),r.getReason());
    }
    /** Displays sustainability analytics for the selected period. */
    private void analytics(Scanner s,User u) throws Exception {
        String period=ConsoleInput.readNonEmptyString(s,"Period (7/30/ALL): ").toUpperCase(java.util.Locale.ROOT);
        var a=c.reportAnalyticsService.generate(u,period);
        System.out.printf("Meals rescued: %d%nMoney saved: RM %.2f%nWaste: %.2f kg%nLeftover portions: %d%nWaste records: %d%n",a.get("mealsRescued").getAsLong(),a.get("moneySavedCents").getAsLong()/100.0,a.get("recordedWasteKg").getAsDouble(),a.get("leftoverPortions").getAsLong(),a.get("totalWasteRecords").getAsInt());
        var statuses=a.getAsJsonObject("reservationStatuses"); for(String key:new String[]{"reserved","collected","cancelled","expired"}) System.out.println(key+": "+statuses.get(key).getAsInt());
        for(var item:a.getAsJsonArray("dailyTrend")) { var row=item.getAsJsonObject(); System.out.println(row.get("date").getAsString()+": "+row.get("mealsRescued").getAsLong()+" meals"); }
        for(var item:a.getAsJsonArray("wasteByCategory")) { var row=item.getAsJsonObject(); System.out.printf("%s: %.2f kg%n",row.get("category").getAsString(),row.get("wasteKg").getAsDouble()); }
        for(var item:a.getAsJsonArray("wasteReasons")) { var row=item.getAsJsonObject(); System.out.println(row.get("reason").getAsString()+": "+row.get("count").getAsInt()+" records"); }
    }
}
