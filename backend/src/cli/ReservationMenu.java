package cli;

import java.util.Scanner;
import java.io.IOException;

import model.User;
import model.Reservation;
import model.ReservationStatus;
import model.FoodItem;

import exception.InvalidReservationException;
import exception.InvalidQuantityException;
import exception.InsufficientStockException;
import exception.StorageFullException;

/**
 * Provides reservation and collection operations through the CLI.
 * Reuses the existing FoodLoop reservation service.
 */
public class ReservationMenu implements ConsoleMenu {

    private final ConsoleContext context;

    public ReservationMenu(ConsoleContext context) {
        this.context = context;
    }

    /**
     * Displays reservation operations according to the user role.
     */
    @Override
    public void show(Scanner scanner, User currentUser) {

        if (currentUser == null || !currentUser.isActive()) {
            System.out.println("Access denied.");
            return;
        }

        String role = currentUser.getRole();

        boolean student = role.equals("STUDENT");
        boolean cafeteria = role.equals("CAFETERIA");
        boolean admin = role.equals("ADMIN");

        if (!student && !cafeteria && !admin) {
            System.out.println("Access denied.");
            return;
        }

        while (true) {

            System.out.println("\n================================");
            System.out.println("       RESERVATION MENU");
            System.out.println("================================");

            System.out.println("1. View All Reservations");
            System.out.println("2. View Active Reservations");
            System.out.println("3. View Reservation History");
            System.out.println("4. View Reservation Details");

            if (student) {
                System.out.println("5. Reserve Food");
                System.out.println("6. Cancel Reservation");
            }

            if (cafeteria) {
                System.out.println("7. Confirm Collection");
            }

            System.out.println("0. Back");

            int choice = ConsoleInput.readInt(
                    scanner, "Enter your choice: ");

            try {

                context.reservationService.expireDue();

                switch (choice) {

                    case 1:
                        displayReservations(currentUser, "ALL");
                        break;

                    case 2:
                        displayReservations(currentUser, "ACTIVE");
                        break;

                    case 3:
                        displayHistory(scanner, currentUser);
                        break;

                    case 4:
                        viewDetails(scanner, currentUser);
                        break;

                    case 5:
                        if (student) {
                            reserveFood(scanner, currentUser);
                        } else {
                            System.out.println("Access denied.");
                        }
                        break;

                    case 6:
                        if (student) {
                            cancelReservation(scanner, currentUser);
                        } else {
                            System.out.println("Access denied.");
                        }
                        break;

                    case 7:
                        if (cafeteria) {
                            confirmCollection(scanner, currentUser);
                        } else {
                            System.out.println("Access denied.");
                        }
                        break;

                    case 0:
                        return;

                    default:
                        System.out.println("Invalid choice.");
                }

            } catch (InvalidReservationException
                    | InvalidQuantityException
                    | InsufficientStockException
                    | StorageFullException e) {

                System.out.println("Error: " + e.getMessage());

            } catch (IOException e) {

                System.out.println(
                        "Unable to complete operation: "
                        + e.getMessage());

            } catch (IllegalArgumentException e) {

                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    /**
     * Retrieves the food name without affecting historical records.
     */
    private String foodName(Reservation reservation) {

        try {
            FoodItem food = context.foodService.findById(
                    reservation.getFoodId());

            return food == null
                    ? "Unavailable Food"
                    : food.getFoodName();

        } catch (IllegalArgumentException e) {
            return "Unavailable Food";
        }
    }

    /**
     * Displays reservations using existing role-based filtering.
     */
    private void displayReservations(User actor, String filter) {

        Reservation[] reservations =
                context.reservationService.listFor(actor);

        int displayed = 0;

        System.out.println("\n========== RESERVATIONS ==========");

        // Newest records first.
        for (int i = reservations.length - 1; i >= 0; i--) {

            Reservation r = reservations[i];

            boolean active =
                    r.getStatus() == ReservationStatus.RESERVED;

            if (filter.equals("ACTIVE") && !active) {
                continue;
            }

            if (filter.equals("HISTORY") && active) {
                continue;
            }

            System.out.println("Record "+(displayed+1));
            printReservation(r);
            displayed++;
        }

        if (displayed == 0) {
            System.out.println("No reservations found.");
        }

        System.out.println("Total records: " + displayed);
    }

    /**
     * Displays information from an existing reservation object.
     */
    private void printReservation(Reservation r) {

        System.out.println("--------------------------------");


        System.out.println("Food           : " + foodName(r));
        System.out.println("Quantity       : " + r.getQuantity());

        System.out.printf("Total Price    : RM %.2f%n",
                r.getTotalPriceCents() / 100.0);

        System.out.println("Reserved At    : " + r.getReservedAt());

        System.out.println("Deadline       : "
                + r.getCollectionDeadline());

        System.out.println("Status         : " + r.getStatus());

        if (r.getCollectedAt() != null) {
            System.out.println("Collected At   : "
                    + r.getCollectedAt());
        }

        System.out.println("--------------------------------");
    }

    /**
     * Displays reservation history with optional status and ID search.
     */
    private void displayHistory(Scanner scanner, User actor) {

        System.out.println("\n========== RESERVATION HISTORY ==========");
        System.out.println("1. All Completed/Closed Reservations");
        System.out.println("2. Collected");
        System.out.println("3. Cancelled");
        System.out.println("4. Expired");
        System.out.println("0. Back");

        int choice = ConsoleInput.readInt(
                scanner, "Choose status: ");

        if (choice == 0) {
            return;
        }

        if (choice < 1 || choice > 4) {
            System.out.println("Invalid choice.");
            return;
        }

        System.out.print("Search food name or ID (Enter for all): ");
        String query = scanner.nextLine().trim()
                .toLowerCase(java.util.Locale.ROOT);

        Reservation[] reservations =
                context.reservationService.listFor(actor);

        int displayed = 0;

        for (int i = reservations.length - 1; i >= 0; i--) {

            Reservation r = reservations[i];

            ReservationStatus status = r.getStatus();

            boolean matchesStatus =
                    (choice == 1 && status != ReservationStatus.RESERVED)
                    || (choice == 2 && status == ReservationStatus.COLLECTED)
                    || (choice == 3 && status == ReservationStatus.CANCELLED)
                    || (choice == 4 && status == ReservationStatus.EXPIRED);

            boolean matchesSearch = query.isEmpty()
                    || foodName(r).toLowerCase(
                            java.util.Locale.ROOT).contains(query)
                    || r.getReservationId().toLowerCase(
                            java.util.Locale.ROOT).contains(query);

            if (matchesStatus && matchesSearch) {
                printReservation(r);
                displayed++;
            }
        }

        if (displayed == 0) {
            System.out.println("No matching reservations.");
        }
    }

    /**
     * Allows users to view only reservations they can access.
     */
    private void viewDetails(Scanner scanner, User actor) {

        Reservation r=selectReservation(scanner,actor,false);
        if(r!=null) printReservation(r);
    }

    /**
     * Creates a reservation using existing stock and persistence logic.
     */
    private void reserveFood(Scanner scanner, User actor)
            throws InvalidReservationException,
            InvalidQuantityException,
            InsufficientStockException,
            StorageFullException,
            IOException {

        System.out.println("\n========== RESERVE FOOD ==========");

        FoodItem[] foods=context.foodService.browse(null,null,"deadlineAsc");
        FoodItem[] choices=new FoodItem[foods.length]; int count=0;
        for(FoodItem food:foods) { User owner=context.userService.findById(food.getCafeteriaId()); if(food.isAvailable() && owner instanceof model.Cafeteria && owner.isActive()) { choices[count++]=food; System.out.printf("%d. %s | RM %.2f | Stock %d%n",count,food.getFoodName(),food.getDiscountedPriceCents()/100.0,food.getAvailableQuantity()); } }
        if(count==0) { System.out.println("No available food."); return; }
        int selected=ConsoleInput.readInt(scanner,"Food number (0 to cancel): ");
        if(selected==0) return;
        if(selected<1||selected>count) throw new IllegalArgumentException("Invalid number.");
        String foodId=choices[selected-1].getFoodId();

        int quantity = ConsoleInput.readInt(
                scanner, "Enter quantity: ");

        if (!ConsoleInput.confirm(scanner, "Confirm reservation?")) {
            System.out.println("Operation cancelled.");
            return;
        }

        Reservation reservation =
                context.reservationService.reserve(
                        actor, foodId, quantity);

        System.out.println("Reservation created successfully.");

        printReservation(reservation);

        System.out.println(
                "Please collect your food before the deadline.");
    }

    /**
     * Cancels an owned reservation through the existing service.
     */
    private void cancelReservation(Scanner scanner, User actor)
            throws InvalidReservationException, IOException {

        Reservation selected=selectReservation(scanner,actor,true);
        if(selected==null) return;
        String id=selected.getReservationId();

        if (!ConsoleInput.confirm(scanner, "Confirm cancellation?")) {
            System.out.println("Operation cancelled.");
            return;
        }

        Reservation reservation =
                context.reservationService.cancel(actor, id);

        System.out.println("Reservation cancelled successfully.");

        printReservation(reservation);
    }

    /**
     * Confirms collection using existing cafeteria authorization.
     */
    private void confirmCollection(Scanner scanner, User actor)
            throws InvalidReservationException, IOException {

        Reservation selected=selectReservation(scanner,actor,true);
        if(selected==null) return;
        String id=selected.getReservationId();

        if (!ConsoleInput.confirm(scanner, "Confirm food collection?")) {
            System.out.println("Operation cancelled.");
            return;
        }

        Reservation reservation =
                context.reservationService.collect(actor, id);

        System.out.println("Collection confirmed successfully.");

        printReservation(reservation);
    }
    /** Selects an accessible reservation using a numbered menu. */
    private Reservation selectReservation(Scanner s,User actor,boolean activeOnly) {
        Reservation[] all=context.reservationService.listFor(actor), choices=new Reservation[all.length]; int n=0;
        for(int i=all.length-1;i>=0;i--) { Reservation r=all[i]; if(activeOnly && r.getStatus()!=ReservationStatus.RESERVED) continue; choices[n++]=r; System.out.printf("%d. %s | %s | Qty %d | %s%n",n,foodName(r),r.getStatus(),r.getQuantity(),r.getReservedAt()); }
        if(n==0) { System.out.println("No reservations."); return null; }
        int selected=ConsoleInput.readInt(s,"Reservation number (0 to cancel): "); if(selected==0) return null; if(selected<1||selected>n) throw new IllegalArgumentException("Invalid number."); return choices[selected-1];
    }
}
