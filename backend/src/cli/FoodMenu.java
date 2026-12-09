package cli;
import java.util.Scanner;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import model.*;
/** Food browsing and cafeteria listing management. */
public class FoodMenu implements ConsoleMenu {
    private final ConsoleContext context;
    public FoodMenu(ConsoleContext context) { this.context=context; }
    private String ask(Scanner s,String p) { return AuthMenu.ask(s,p); }
    private String optional(Scanner s,String p) { System.out.print(p); return s.nextLine().trim(); }
    private long cents(Scanner s,String p) { return new BigDecimal(ask(s,p)).movePointRight(2).longValueExact(); }
    /** Display role-specific food operations. */
    public void show(Scanner s,User u) {
        if(u==null || !u.isActive()) return;
        boolean cafe=u instanceof Cafeteria;
        while(true) {
            System.out.println("\n1. Browse / search / filter food\n2. Food details");
            if(cafe) System.out.println("3. My listings\n4. Add food\n5. Edit food\n6. Deactivate food\n7. Upload food image");
            System.out.println("0. Back");
            try {
                int choice=ConsoleInput.readInt(s,"Choice: ");
                if(choice==0) return;
                if(choice==1) { browse(s); continue; }
                if(choice==2) {
                    FoodItem f=select(s, cafe ? context.foodService.listOwned(u) : available());
                    if(!visible(f) && !(cafe && f.getCafeteriaId().equals(u.getUserId()))) throw new IllegalArgumentException("Food unavailable.");
                    print(f); continue;
                }
                if(!cafe) { System.out.println("Invalid choice or access denied."); continue; }
                switch(choice) {
                    case 3: list(context.foodService.listOwned(u)); break;
                    case 4: print(context.foodService.addFood(u,readFood(s,u,null))); break;
                    case 5: { FoodItem f=owned(s,u); print(context.foodService.updateFood(u,f.getFoodId(),readFood(s,u,f))); break; }
                    case 6: { FoodItem f=owned(s,u); synchronized(context.reservationService) { if(context.reservationService.hasPendingReservations(f.getFoodId())) throw new IllegalArgumentException("Pending reservations exist."); if(ConsoleInput.confirm(s,"Deactivate listing?")) { context.foodService.deactivateFood(u,f.getFoodId()); System.out.println("Listing deactivated."); } } break; }
                    case 7: { FoodItem f=owned(s,u); if(!f.isActive()) throw new IllegalArgumentException("Inactive listing."); java.nio.file.Path p=java.nio.file.Path.of(ask(s,"Image file path: ")); if(java.nio.file.Files.size(p)>5*1024*1024) throw new IllegalArgumentException("Image exceeds 5 MB."); context.foodImageService.saveImage(f.getFoodId(),java.nio.file.Files.readAllBytes(p)); System.out.println("Image saved."); break; }
                    default: System.out.println("Invalid choice.");
                }
            } catch(Exception e) { System.out.println("Error: "+e.getMessage()); }
        }
    }
    private boolean visible(FoodItem f) { User owner=context.userService.findById(f.getCafeteriaId()); return f.isAvailable() && owner instanceof Cafeteria && owner.isActive(); }
    /** Selects a listing belonging to the current cafeteria. */
    private FoodItem owned(Scanner s,User u) { FoodItem f=select(s,context.foodService.listOwned(u)); if(!f.getCafeteriaId().equals(u.getUserId())) throw new SecurityException("Not your listing."); return f; }
    /** Search and filter available listings using the existing service. */
    private void browse(Scanner s) {
        String q=optional(s,"Search (blank for all): "), cat=optional(s,"Category (blank for all): "), cafe=optional(s,"Cafeteria name (blank for all): ");
        String min=optional(s,"Minimum RM (blank for 0): "), max=optional(s,"Maximum RM (blank for unlimited): ");
        long lo=min.isEmpty()?0:new BigDecimal(min).movePointRight(2).longValueExact(), hi=max.isEmpty()?Long.MAX_VALUE:new BigDecimal(max).movePointRight(2).longValueExact();
        if(lo<0 || hi<lo) throw new IllegalArgumentException("Invalid price range.");
        int order=ConsoleInput.readInt(s,"Sort: 1 deadline, 2 price ascending, 3 price descending: ");
        if(order<1 || order>3) throw new IllegalArgumentException("Invalid sort.");
        int count=0;
        for(FoodItem f:context.foodService.browse(q,cat,order==2?"priceAsc":order==3?"priceDesc":"deadlineAsc")) {
            if(visible(f) && (cafe.isEmpty() || ownerName(f).toLowerCase(java.util.Locale.ROOT).contains(cafe.toLowerCase(java.util.Locale.ROOT))) && f.getDiscountedPriceCents()>=lo && f.getDiscountedPriceCents()<=hi) { System.out.print((++count)+". "); print(f); }
        }
        System.out.println("Matching listings: "+count);
    }
    /** Read listing fields; existing stock and dates are preserved on edits. */
    private FoodItem readFood(Scanner s,User u,FoodItem old) {
        String name=ask(s,"Food name: "), desc=optional(s,"Description: "), category=ask(s,"Category: ");
        long original=cents(s,"Original price RM: "), discount=cents(s,"Discounted price RM: ");
        int qty=old==null?ConsoleInput.readInt(s,"Quantity: "):old.getInitialQuantity();
        LocalDateTime prepared=old==null?LocalDateTime.parse(ask(s,"Prepared at (yyyy-MM-ddTHH:mm): ")):old.getPreparedAt();
        LocalDateTime deadline=old==null?LocalDateTime.parse(ask(s,"Deadline (yyyy-MM-ddTHH:mm): ")):old.getCollectionDeadline();
        return new FoodItem(old==null?"TEMP":old.getFoodId(),u.getUserId(),name,desc,category,original,discount,qty,old==null?qty:old.getAvailableQuantity(),prepared,deadline,optional(s,"Allergens: "),optional(s,"Dietary info: "),old==null||old.isActive());
    }
    private String ownerName(FoodItem f) { User u=context.userService.findById(f.getCafeteriaId()); return u instanceof Cafeteria c?c.getCafeteriaName():"Unavailable"; }
    /** Retrieves available listings from active cafeterias. */
    private FoodItem[] available() { FoodItem[] all=context.foodService.browse(null,null,"deadlineAsc"); FoodItem[] result=new FoodItem[all.length]; int n=0; for(FoodItem f:all) if(visible(f)) result[n++]=f; return java.util.Arrays.copyOf(result,n); }
    private void list(FoodItem[] foods) { for(int i=0;i<foods.length;i++) { System.out.print((i+1)+". "); print(foods[i]); } if(foods.length==0) System.out.println("No listings."); }
    /** Allows users to select a food listing by number. */
    private FoodItem select(Scanner s,FoodItem[] foods) { list(foods); if(foods.length==0) throw new IllegalArgumentException("No listings."); int n=ConsoleInput.readInt(s,"Food number (0 to cancel): "); if(n<1||n>foods.length) throw new IllegalArgumentException("Selection cancelled or invalid."); return foods[n-1]; }
    private void print(FoodItem f) {
        User owner=context.userService.findById(f.getCafeteriaId());
        System.out.printf("%s | %s%nCafeteria: %s%nOriginal RM %.2f | Discounted RM %.2f | Stock %d/%d%nPrepared: %s | Deadline: %s%n%s | Allergens: %s | Dietary: %s%nStatus: %s%n",f.getFoodName(),f.getCategory(),ownerName(f),f.getOriginalPriceCents()/100.0,f.getDiscountedPriceCents()/100.0,f.getAvailableQuantity(),f.getInitialQuantity(),f.getPreparedAt(),f.getCollectionDeadline(),f.getDescription(),f.getAllergens(),f.getDietaryInfo(),!f.isActive()?"INACTIVE":f.isExpired()?"EXPIRED":f.getAvailableQuantity()==0?"SOLD_OUT":"ACTIVE");
    }
}
