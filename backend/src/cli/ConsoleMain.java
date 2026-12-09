package cli;

import java.util.Scanner;

/**
 * Entry point for the FoodLoop console interface.
 */
public class ConsoleMain {

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {

            ConsoleContext context = new ConsoleContext();

            while (true) {
                System.out.println("\n================================");
                System.out.println("        FOODLOOP SYSTEM");
                System.out.println("================================");
                System.out.println("1. Login");
                System.out.println("2. Register as Student");
                System.out.println("3. Register as Cafeteria");
                System.out.println("4. Forgot Password");
                System.out.println("0. Exit");

                int choice = ConsoleInput.readInt(
                        scanner, "Enter your choice: ");

                switch (choice) {
                    case 1:
                    case 2:
                    case 3:
                    case 4:
                        System.out.println("Module pending integration.");
                        break;

                    case 0:
                        System.out.println("Goodbye!");
                        return;

                    default:
                        System.out.println("Invalid choice.");
                }
            }

        } catch (Exception e) {
            System.out.println("Unable to start FoodLoop CLI: "
                    + e.getMessage());
        }
    }
}
