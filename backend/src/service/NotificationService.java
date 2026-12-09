package service;

import model.Notification;
import model.User;
import exception.InvalidReservationException;
import exception.StorageFullException;
import java.time.LocalDateTime;
import java.util.UUID;
import util.FileManager;
import java.io.IOException;

/** Manages user notifications and persistent read status. */
public class NotificationService {

    private static final String NOTIFICATION_FILE = "data/notifications.txt";

    private Notification[] notifications = new Notification[5000];

    private int notificationCount = 0;

    /** Creates and stores a user notification. */
    public synchronized void add(String userId, String message)
            throws StorageFullException, IOException {

        if (userId == null || userId.isBlank()
                || message == null || message.isBlank()) {

            throw new IllegalArgumentException(
                    "User ID and message cannot be empty.");
        }

        if (userId.contains("|") || userId.contains("\n")
                || userId.contains("\r")
                || message.contains("|") || message.contains("\n")
                || message.contains("\r")) {

            throw new IllegalArgumentException(
                    "Invalid characters in notification.");
        }

        if (notificationCount >= notifications.length) {

            throw new StorageFullException(
                    "Notification storage is full.");
        }

        String notificationId = UUID.randomUUID().toString();

        Notification notification = new Notification(
                notificationId,
                userId,
                message,
                LocalDateTime.now(),
                false);

        notifications[notificationCount] = notification;
        notificationCount++;

        try {

            save();

        } catch (IOException e) {

            notificationCount--;
            notifications[notificationCount] = null;

            throw e;
        }
    }

    /** Retrieves notifications belonging to the user. */
    public synchronized Notification[] listFor(User actor) {

        int count = 0;

        for (int i = 0; i < notificationCount; i++) {
            if (notifications[i].getUserId().equals(actor.getUserId())) {
                count++;
            }
        }

        Notification[] result = new Notification[count];

        int index = 0;

        for (int i = 0; i < notificationCount; i++) {
            if (notifications[i].getUserId().equals(actor.getUserId())) {
                result[index] = notifications[i];
                index++;
            }
        }

        return result;
    }

    /** Marks a selected notification as read. */
    public synchronized void markRead(User actor, String notificationId)
            throws InvalidReservationException, IOException {

        if (actor == null || !actor.isActive()) {

            throw new InvalidReservationException(
                    "Invalid user.");
        }

        for (int i = 0; i < notificationCount; i++) {

            Notification n = notifications[i];

            if (n.getNotificationId().equals(notificationId)
                    && n.getUserId().equals(actor.getUserId())) {

                if (n.isRead()) {
                    return;
                }

                n.markAsRead();

                try {

                    save();

                } catch (IOException e) {

                    notifications[i] = new Notification(
                            n.getNotificationId(),
                            n.getUserId(),
                            n.getMessage(),
                            n.getCreatedAt(),
                            false);

                    throw e;
                }

                return;
            }
        }

        throw new InvalidReservationException(
                "Notification not found.");
    }

    /** Saves notification records to a text file. */
    public synchronized void save() throws IOException {

        String[] records = new String[notificationCount];

        for (int i = 0; i < notificationCount; i++) {

            Notification n = notifications[i];

            records[i] = n.getNotificationId() + "|"
                    + n.getUserId() + "|"
                    + n.getMessage() + "|"
                    + n.getCreatedAt() + "|"
                    + n.isRead();
        }

        FileManager.writeLines(
                NOTIFICATION_FILE,
                records,
                notificationCount);
    }

    /** Loads notification records from a text file. */
    public synchronized void load() throws IOException {

        FileManager.ensureFileExists(NOTIFICATION_FILE);

        String[] records = FileManager.readLines(
                NOTIFICATION_FILE,
                notifications.length);

        Notification[] loaded = new Notification[notifications.length];

        int count = 0;

        for (int i = 0; i < records.length; i++) {

            String[] parts = records[i].split("\\|", -1);

            if (parts.length != 5) {
                throw new IOException(
                        "Invalid notification record at line " + (i + 1));
            }

            try {

                String notificationId = parts[0];
                String userId = parts[1];
                String message = parts[2];

                LocalDateTime createdAt = LocalDateTime.parse(parts[3]);

                if (!parts[4].equals("true")
                        && !parts[4].equals("false")) {

                    throw new IOException("Invalid read status.");
                }

                boolean read = Boolean.parseBoolean(parts[4]);

                Notification n = new Notification(
                        notificationId,
                        userId,
                        message,
                        createdAt,
                        read);

                loaded[count] = n;
                count++;

            } catch (RuntimeException e) {

                throw new IOException(
                        "Invalid notification at line " + (i + 1), e);
            }
        }

        notifications = loaded;
        notificationCount = count;
    }

    /** Marks all user notifications as read. */
    public synchronized int markAllRead(User actor)
            throws InvalidReservationException, IOException {

        if (actor == null || !actor.isActive()) {

            throw new InvalidReservationException(
                    "Invalid user.");
        }

        boolean[] changed = new boolean[notificationCount];

        int updatedCount = 0;

        for (int i = 0; i < notificationCount; i++) {

            Notification n = notifications[i];

            if (n.getUserId().equals(actor.getUserId())
                    && !n.isRead()) {

                n.markAsRead();

                changed[i] = true;
                updatedCount++;
            }
        }

        if (updatedCount == 0) {
            return 0;
        }

        try {

            save();

        } catch (IOException e) {

            // Restore previous read status if saving fails
            for (int i = 0; i < notificationCount; i++) {

                if (changed[i]) {

                    Notification n = notifications[i];

                    notifications[i] = new Notification(
                            n.getNotificationId(),
                            n.getUserId(),
                            n.getMessage(),
                            n.getCreatedAt(),
                            false);
                }
            }

            throw e;
        }

        return updatedCount;
    }
}
