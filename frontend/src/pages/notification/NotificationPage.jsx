import { useState, useEffect } from "react";
import {
  getNotifications,
  markNotificationRead
} from "../../services/api";
import "./NotificationPage.css";

function NotificationPage({ onBack }) {

  const [notifications, setNotifications] = useState([]);
  const [filter, setFilter] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [updatingId, setUpdatingId] = useState(null);

  async function loadNotifications() {
    setLoading(true);
    setError("");

    try {
      const data = await getNotifications();
      setNotifications(data);
    } catch (error) {
      setError(error.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadNotifications();
  }, []);

  async function handleMarkRead(notificationId) {

    if (updatingId !== null) {
      return;
    }

    setUpdatingId(notificationId);
    setError("");

    try {
      await markNotificationRead(notificationId);
      await loadNotifications();
    } catch (error) {
      setError(error.message);
    } finally {
      setUpdatingId(null);
    }
  }

  const unreadCount = notifications.filter(
    notification => !notification.read
  ).length;

  const filteredNotifications = notifications.filter(
    notification =>
      filter === "ALL" || !notification.read
  );

  return (
    <div className="notification-page">

      <button
        className="notification-back"
        onClick={onBack}
      >
        ← Back to Dashboard
      </button>

      <h1>Notifications</h1>

      <p className="notification-subtitle">
        Stay updated with your FoodLoop activities.
      </p>

      <div className="notification-summary">
        <p>Unread Notifications</p>
        <h2>{unreadCount}</h2>
      </div>

      <div className="notification-filters">

        <button
          className={filter === "ALL" ? "filter-active" : ""}
          onClick={() => setFilter("ALL")}
        >
          All
        </button>

        <button
          className={filter === "UNREAD" ? "filter-active" : ""}
          onClick={() => setFilter("UNREAD")}
        >
          Unread ({unreadCount})
        </button>

      </div>

      {loading && (
        <p>Loading notifications...</p>
      )}

      {error && (
        <p className="notification-error">
          {error}
        </p>
      )}

      <div className="notification-list">

        {!loading && !error &&
          filteredNotifications.length === 0 && (

          <div className="notification-empty">

            <h3>
              {filter === "UNREAD"
                ? "All caught up!"
                : "No notifications"}
            </h3>

            <p>
              {filter === "UNREAD"
                ? "You have no unread notifications."
                : "Your notifications will appear here."}
            </p>

          </div>
        )}

        {!loading && filteredNotifications.map(notification => (

          <div
            key={notification.notificationId}
            className={
              "notification-card " +
              (notification.read ? "read" : "unread")
            }
          >

            <div className="notification-card-header">

              <span className="notification-icon">
                {notification.read ? "✓" : "🔔"}
              </span>

              <div className="notification-content">

                <p className="notification-message">
                  {notification.message}
                </p>

                <p className="notification-date">
                  {new Date(
                    notification.createdAt
                  ).toLocaleString()}
                </p>

              </div>

              {!notification.read && (
                <span className="notification-dot"></span>
              )}

            </div>

            {!notification.read && (

              <div className="notification-actions">

                <button
                  disabled={updatingId !== null}
                  onClick={() =>
                    handleMarkRead(notification.notificationId)
                  }
                >
                  {updatingId === notification.notificationId
                    ? "Updating..."
                    : "Mark as Read"}
                </button>

              </div>
            )}

          </div>

        ))}

      </div>

    </div>
  );
}

export default NotificationPage;