import { useEffect, useState } from "react";

import {
  getNotificationOverview,
  markNotificationRead,
  markAllNotificationsRead
} from "../../services/api";

import "./NotificationPage.css";

function NotificationIcon({ type, size = 22 }) {

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.6"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {type === "RESERVATION" ? (
        <>
          <rect x="5" y="4" width="14" height="17" rx="2" />
          <path d="M9 9h6M9 13h6M9 17h4" />
        </>
      ) : type === "COLLECTED" ? (
        <>
          <circle cx="12" cy="12" r="9" />
          <path d="m8 12 3 3 5-6" />
        </>
      ) : type === "CANCELLED" ? (
        <>
          <circle cx="12" cy="12" r="9" />
          <path d="m9 9 6 6M15 9l-6 6" />
        </>
      ) : type === "REMINDER" || type === "EXPIRED" ? (
        <>
          <circle cx="12" cy="12" r="9" />
          <path d="M12 7v5l3 2" />
        </>
      ) : type === "READ_ALL" ? (
        <>
          <path d="m3 12 4 4 9-9" />
          <path d="m12 16 9-9" />
        </>
      ) : type === "REFRESH" ? (
        <>
          <path d="M20 8a9 9 0 1 0 1 7" />
          <path d="M20 3v5h-5" />
        </>
      ) : (
        <>
          <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
          <path d="M10 21h4" />
        </>
      )}
    </svg>
  );
}

function formatTime(value) {

  if (!value) return "";

  return new Date(value).toLocaleString("en-MY", {
    day: "numeric",
    month: "short",
    hour: "numeric",
    minute: "2-digit"
  });
}

function NotificationPage() {

  const [overview, setOverview] = useState(null);

  const [filter, setFilter] = useState("ALL");

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [updating, setUpdating] = useState(null);

  const [refresh, setRefresh] = useState(0);

  const notifications = overview?.notifications || [];

  useEffect(() => {

    let cancelled = false;

    async function loadNotifications(showLoading = false) {

      if (showLoading) {
        setLoading(true);
      }

      try {

        const result =
          await getNotificationOverview(filter);

        if (!cancelled) {
          setOverview(result);
          setError("");
        }

      } catch (err) {

        if (!cancelled) {
          setError(
            err.message ||
            "Unable to load notifications."
          );
        }

      } finally {

        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadNotifications(true);

    const timer = setInterval(() => {
      loadNotifications();
    }, 10000);

    return () => {
      cancelled = true;
      clearInterval(timer);
    };

  }, [filter, refresh]);

  async function handleMarkRead(notification) {

    if (notification.read || updating !== null) {
      return;
    }

    setUpdating(notification.notificationId);
    setError("");

    try {

      await markNotificationRead(
        notification.notificationId
      );

      setRefresh(value => value + 1);

      window.dispatchEvent(
        new Event("foodloop:badges-refresh")
      );

    } catch (err) {

      setError(
        err.message || "Unable to mark as read."
      );

    } finally {
      setUpdating(null);
    }
  }

  async function handleMarkAllRead() {

    if (updating !== null) return;

    setUpdating("ALL");
    setError("");

    try {

      await markAllNotificationsRead();

      setRefresh(value => value + 1);

      window.dispatchEvent(
        new Event("foodloop:badges-refresh")
      );

    } catch (err) {

      setError(
        err.message ||
        "Unable to mark all notifications as read."
      );

    } finally {
      setUpdating(null);
    }
  }

  return (
    <main className="np-page">

      {/* Page Header */}

      <header className="np-heading">

        <div>

          <h1>Notifications</h1>

          <p>
            Stay updated with your FoodLoop activities.
          </p>

        </div>

        <div className="np-heading-actions">

          <button
            type="button"
            className="np-refresh"
            aria-label="Refresh notifications"
            onClick={() =>
              setRefresh(value => value + 1)
            }
          >
            <NotificationIcon type="REFRESH" size={19} />
          </button>

          <button
            type="button"
            className="np-read-all"
            aria-label="Mark all notifications as read"
            disabled={
              updating !== null ||
              !overview?.unreadCount
            }
            onClick={handleMarkAllRead}
          >
            <NotificationIcon type="READ_ALL" size={19} />

            <span>
              {updating === "ALL"
                ? "Updating..."
                : "Mark all as read"}
            </span>
          </button>

        </div>

      </header>

      {/* Notification Tabs */}

      <div className="np-tabs">

        <button
          type="button"
          className={filter === "ALL" ? "active" : ""}
          aria-pressed={filter === "ALL"}
          onClick={() => setFilter("ALL")}
        >

          All

          <span className="np-count">
            {overview?.totalCount ?? "—"}
          </span>

        </button>

        <button
          type="button"
          className={filter === "UNREAD" ? "active" : ""}
          aria-pressed={filter === "UNREAD"}
          onClick={() => setFilter("UNREAD")}
        >

          Unread

          <span className="np-count">
            {overview?.unreadCount ?? "—"}
          </span>

        </button>

      </div>

      {error && (
        <div className="np-error" role="alert">
          {error}
        </div>
      )}

      {/* Notification Content */}

      {loading ? (

        <div className="np-empty">
          Loading notifications...
        </div>

      ) : notifications.length === 0 ? (

        <div className="np-empty">

          <div className="np-empty-art">

            <div className="np-art-card np-art-back">
              <span />
              <span />
              <span />
            </div>

            <div className="np-art-card np-art-front">

              <NotificationIcon
                type="GENERAL"
                size={30}
              />

              <div>
                <span />
                <span />
              </div>

            </div>

            <div className="np-art-check">

              <NotificationIcon
                type="COLLECTED"
                size={25}
              />

            </div>

          </div>

          <h3>
            {filter === "UNREAD"
              ? "You're all caught up!"
              : "No notifications yet"}
          </h3>

          <p>
            {filter === "UNREAD"
              ? "You have no unread notifications."
              : "Your FoodLoop updates will appear here."}
          </p>

          <button
            type="button"
            className="np-empty-button"
            onClick={() => {
              setFilter("ALL");
              setRefresh(value => value + 1);
            }}
          >
            {filter === "UNREAD"
              ? "View all notifications"
              : "Refresh notifications"}
          </button>

        </div>

      ) : (

        <section className="np-inbox">

          <div className="np-section-heading">

            <h2>
              {filter === "UNREAD"
                ? "Unread notifications"
                : "Recent notifications"}
            </h2>

            <span>
              {notifications.length} notifications
            </span>

          </div>

          {notifications.map(notification => (

            <button
              type="button"
              key={notification.notificationId}
              className={
                `np-notification ${notification.read
                  ? "read"
                  : "unread"
                }`
              }
              disabled={updating !== null}
              onClick={() =>
                handleMarkRead(notification)
              }
              aria-label={
                notification.read
                  ? notification.title
                  : `Mark as read: ${notification.title}`
              }
            >

              <div className={`np-icon ${notification.type?.toLowerCase() || "general"}`}>

                <NotificationIcon
                  type={notification.type}
                />

              </div>

              <div className="np-content">

                <strong>
                  {notification.title ||
                    "FoodLoop Update"}
                </strong>

                <p>
                  {notification.message}
                </p>

                <span className="np-time">
                  {formatTime(notification.createdAt)}
                </span>

              </div>

              {!notification.read && (

                <span
                  className="np-unread-dot"
                  aria-label="Unread"
                />

              )}

            </button>

          ))}

        </section>

      )
      }

    </main >
  );
}

export default NotificationPage;