package cli;

import java.util.Scanner;
import java.io.IOException;

import model.User;
import model.Notification;

import exception.InvalidReservationException;

/**
 * Provides notification viewing and read-status management.
 */
public class NotificationMenu implements ConsoleMenu {

    private final ConsoleContext context;

    public NotificationMenu(ConsoleContext context) {
        this.context = context;
    }

    /**
     * Displays notification operations for the authenticated user.
     */
    @Override
    public void show(Scanner scanner, User currentUser) {

        if (currentUser == null || !currentUser.isActive()) {
            System.out.println("Access denied.");
            return;
        }

        while (true) {

            System.out.println("\n================================");
            System.out.println("       NOTIFICATION MENU");
            System.out.println("================================");

            System.out.println("Unread notifications: "
                    + countUnread(currentUser));

            System.out.println("1. View All Notifications");
            System.out.println("2. View Unread Notifications");
            System.out.println("3. Mark Notification as Read");
            System.out.println("4. Mark All Notifications as Read");
            System.out.println("0. Back");

            int choice = ConsoleInput.readInt(
                    scanner, "Enter your choice: ");

            try {

                switch (choice) {

                    case 1:
                        displayNotifications(currentUser, false);
                        break;

                    case 2:
                        displayNotifications(currentUser, true);
                        break;

                    case 3:
                        markNotificationRead(scanner, currentUser);
                        break;

                    case 4:
                        markAllRead(scanner, currentUser);
                        break;

                    case 0:
                        return;

                    default:
                        System.out.println("Invalid choice.");
                }

            } catch (InvalidReservationException e) {

                System.out.println("Error: " + e.getMessage());

            } catch (IOException e) {

                System.out.println(
                        "Unable to save notification changes: "
                        + e.getMessage());

            } catch (IllegalArgumentException e) {

                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    /**
     * Counts unread notifications belonging to the current user.
     */
    private int countUnread(User actor) {

        Notification[] notifications =
                context.notificationService.listFor(actor);

        int count = 0;

        for (Notification notification : notifications) {

            if (!notification.isRead()) {
                count++;
            }
        }

        return count;
    }

    /**
     * Displays all or unread notifications using existing arrays.
     */
    private void displayNotifications(
            User actor, boolean unreadOnly) {

        Notification[] notifications =
                context.notificationService.listFor(actor);

        int displayed = 0;

        System.out.println("\n========== NOTIFICATIONS ==========");

        for (int i = notifications.length - 1; i >= 0; i--) {

            Notification notification = notifications[i];

            if (unreadOnly && notification.isRead()) {
                continue;
            }

            System.out.println("--------------------------------");

            System.out.println("Notification ID: "
                    + notification.getNotificationId());

            System.out.println("Created At     : "
                    + notification.getCreatedAt());

            System.out.println("Status         : "
                    + (notification.isRead() ? "READ" : "UNREAD"));

            System.out.println("Message        : "
                    + notification.getMessage());

            System.out.println("--------------------------------");

            displayed++;
        }

        if (displayed == 0) {
            System.out.println("No notifications found.");
        }

        System.out.println("Total displayed: " + displayed);
    }

    /**
     * Marks a selected notification as read and saves the change.
     */
    private void markNotificationRead(
            Scanner scanner, User actor)
            throws InvalidReservationException, IOException {

        displayNotifications(actor, true);

        String id = ConsoleInput.readNonEmptyString(
                scanner, "Enter notification ID: ");

        context.notificationService.markRead(actor, id);

        System.out.println("Notification marked as read.");
    }

    /**
     * Marks all notifications belonging to the user as read.
     */
    private void markAllRead(Scanner scanner, User actor)
            throws InvalidReservationException, IOException {

        if (!ConsoleInput.confirm(
                scanner, "Mark all notifications as read?")) {

            System.out.println("Operation cancelled.");
            return;
        }

        int updated = context.notificationService.markAllRead(actor);

        System.out.println(updated
                + " notification(s) marked as read.");
    }
}
