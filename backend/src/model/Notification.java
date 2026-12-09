
package model;

import java.time.LocalDateTime;

/** Represents a user notification and its read status. */
public class Notification {

    private final String notificationId;
    private final String userId;
    private final String message;
    private final LocalDateTime createdAt;
    private boolean read;

    public Notification(String notificationId,
                        String userId,
                        String message,
                        LocalDateTime createdAt,
                        boolean read) {

        this.notificationId = notificationId;
        this.userId = userId;
        this.message = message;
        this.createdAt = createdAt;
        this.read = read;
    }

    public String getNotificationId() {
        return notificationId;
    }

    public String getUserId() {
        return userId;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isRead() {
        return read;
    }

    public void markAsRead() {
        read = true;
    }
}
