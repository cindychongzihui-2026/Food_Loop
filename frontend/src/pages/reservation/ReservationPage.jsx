import { useEffect, useState } from "react";

import {
  getReservationHistory,
  collectReservation,
  cancelReservation,
  getFoodImageUrl,
  markOrdersSeen,
  getToken
} from "../../services/api";

import FoodLoopLogo from "../../assets/foodloop-logo.png";

import "./ReservationPage.css";

const statuses = [
  { value: "ALL", label: "All Orders" },
  { value: "RESERVED", label: "Reserved" },
  { value: "COLLECTED", label: "Collected" },
  { value: "CANCELLED", label: "Cancelled" },
  { value: "EXPIRED", label: "Expired" }
];

function formatMoney(cents) {
  return new Intl.NumberFormat("en-MY", {
    style: "currency",
    currency: "MYR"
  }).format(cents / 100);
}

function formatDate(value) {

  if (!value) return "—";

  return new Date(value).toLocaleString("en-MY", {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "numeric",
    minute: "2-digit"
  });
}

function Icon({ name, size = 20 }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {name === "search" && (
        <>
          <circle cx="10.5" cy="10.5" r="6.5" />
          <path d="m16 16 5 5" />
        </>
      )}

      {name === "food" && (
        <>
          <path d="M4 3v7a3 3 0 0 0 6 0V3M7 3v18" />
          <path d="M18 3c-3 3-4 6-4 10h4v8M18 3v10" />
        </>
      )}

      {name === "orders" && (
        <>
          <rect x="5" y="3" width="14" height="18" rx="2" />
          <path d="M9 8h6M9 12h6M9 16h4" />
        </>
      )}

      {name === "clock" && (
        <>
          <circle cx="12" cy="12" r="9" />
          <path d="M12 7v5l3 2" />
        </>
      )}

      {name === "check" && (
        <>
          <circle cx="12" cy="12" r="9" />
          <path d="m8 12 3 3 5-6" />
        </>
      )}

      {name === "wallet" && (
        <>
          <rect x="3" y="5" width="18" height="15" rx="2" />
          <path d="M3 9h18M16 13h5v4h-5z" />
        </>
      )}

      {name === "location" && (
        <>
          <path d="M20 10c0 6-8 11-8 11S4 16 4 10a8 8 0 1 1 16 0Z" />
          <circle cx="12" cy="10" r="2.5" />
        </>
      )}

      {name === "refresh" && (
        <>
          <path d="M20 8a9 9 0 1 0 1 7" />
          <path d="M20 3v5h-5" />
        </>
      )}
    </svg>
  );
}

function FoodThumbnail({ reservation }) {

  return (
    <div className="rp-thumbnail">

      {reservation.imageUrl ? (

        <img
          src={getFoodImageUrl(reservation.imageUrl)}
          alt={reservation.foodName}
          loading="lazy"
        />

      ) : (

        <Icon name="food" size={32} />

      )}

    </div>
  );
}

function StatusBadge({ status }) {

  return (
    <span className={`rp-status ${status.toLowerCase()}`}>
      {status}
    </span>
  );
}

function ReservationPage({ role = "STUDENT" }) {

  const isCafeteria = role === "CAFETERIA";

  const [history, setHistory] = useState(null);

  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("ALL");

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [refresh, setRefresh] = useState(0);

  const [selectedOrder, setSelectedOrder] = useState(null);
  const [action, setAction] = useState(null);

  const [processing, setProcessing] = useState(false);
  const [actionError, setActionError] = useState("");

  const reservations = history?.reservations || [];

  useEffect(() => {

    let cancelled = false;

    async function loadHistory() {

      setLoading(true);
      setError("");

      const token = getToken();

      try {

        const result = await getReservationHistory(
          query,
          status
        );

        if (!cancelled && getToken() === token) {

          setHistory(result);

          // Mark the successfully loaded orders as seen.
          if (
            result.orderVersion &&
            query.trim() === "" &&
            status === "ALL"
          ) {

            try {

              await markOrdersSeen(result.orderVersion);

              if (!cancelled && getToken() === token) {

                window.dispatchEvent(
                  new Event("foodloop:badges-refresh")
                );

              }

            } catch (badgeError) {

              console.warn(
                "Unable to mark orders as seen:",
                badgeError.message
              );

            }
          }
        }

      } catch (err) {

        if (!cancelled) {
          setError(
            err.message || "Failed to load reservations."
          );
        }

      } finally {

        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    const timer = setTimeout(loadHistory, 250);

    return () => {
      cancelled = true;
      clearTimeout(timer);
    };

  }, [query, status, refresh]);

  function openAction(reservation, nextAction) {

    setSelectedOrder(reservation);
    setAction(nextAction);
    setActionError("");
    setSuccess("");
  }

  function closeAction() {

    if (!processing) {
      setSelectedOrder(null);
      setAction(null);
      setActionError("");
    }
  }

  async function confirmAction() {

    if (!selectedOrder || processing) return;

    setProcessing(true);
    setActionError("");

    try {

      if (action === "collect") {

        await collectReservation(
          selectedOrder.reservationId
        );

        setSuccess(
          "Collection confirmed successfully."
        );

      } else if (action === "cancel") {

        await cancelReservation(
          selectedOrder.reservationId
        );

        setSuccess(
          "Reservation cancelled successfully."
        );
      }

      setSelectedOrder(null);
      setAction(null);

      setRefresh(value => value + 1);

    } catch (err) {

      setActionError(
        err.message || "Unable to complete this action."
      );

    } finally {
      setProcessing(false);
    }
  }

  const statistics = [
    {
      label: "Total Orders",
      value: history?.totalReservations,
      icon: "orders"
    },
    {
      label: isCafeteria
        ? "Pending Collection"
        : "Awaiting Pickup",
      value: history?.reservedCount,
      icon: "clock"
    },
    {
      label: "Collected",
      value: history?.collectedCount,
      icon: "check"
    },
    {
      label: isCafeteria
        ? "Portions Collected"
        : "Money Saved",
      value: isCafeteria
        ? history?.collectedPortions
        : history
          ? formatMoney(history.moneySavedCents)
          : null,
      icon: isCafeteria ? "food" : "wallet"
    }
  ];

  return (
    <main className="rp-page">

      {/* Heading */}
      <header className="rp-heading">

        <div>
          <h1>
            {isCafeteria ? "Reservations" : "My Orders"}
          </h1>

          <p>
            {isCafeteria
              ? "Manage incoming food orders and collection."
              : "Manage your reservations and collection history."}
          </p>
        </div>

        <button
          type="button"
          className="rp-refresh"
          aria-label="Refresh reservations"
          onClick={() =>
            setRefresh(value => value + 1)
          }
        >
          <Icon name="refresh" />
        </button>

      </header>

      {/* Statistics */}
      <section className="rp-stats">

        {statistics.map(item => (

          <article
            key={item.label}
            className="rp-stat-card"
          >

            <div className="rp-stat-icon">
              <Icon name={item.icon} />
            </div>

            <div>
              <span>{item.label}</span>
              <strong>{item.value ?? "—"}</strong>
            </div>

          </article>

        ))}

      </section>

      {success && (
        <div className="rp-success" role="status">
          <Icon name="check" size={18} />
          {success}
        </div>
      )}

      {/* Search */}
      <div className="rp-search">

        <Icon name="search" />

        <input
          type="search"
          aria-label="Search reservations"
          placeholder={
            isCafeteria
              ? "Search student, food or reservation ID..."
              : "Search your orders..."
          }
          value={query}
          onChange={event =>
            setQuery(event.target.value)
          }
        />

      </div>

      {/* Status Filters */}
      <section className="rp-filters">

        {statuses.map(item => (

          <button
            type="button"
            key={item.value}
            aria-pressed={status === item.value}
            className={
              status === item.value
                ? "active"
                : ""
            }
            onClick={() =>
              setStatus(item.value)
            }
          >
            {item.label}
          </button>

        ))}

      </section>

      <div className="rp-results">

        <h2>
          {isCafeteria
            ? "Reservation List"
            : "Order History"}
        </h2>

        <span>
          {loading
            ? "Loading..."
            : `${reservations.length} orders`}
        </span>

      </div>

      {/* Loading / Error / Empty */}
      {loading ? (

        <div className="rp-empty">
          Loading reservations...
        </div>

      ) : error ? (

        <div className="rp-empty" role="alert">

          <h3>Unable to load reservations</h3>

          <p>{error}</p>

          <button
            className="rp-primary"
            onClick={() =>
              setRefresh(value => value + 1)
            }
          >
            Try Again
          </button>

        </div>

      ) : reservations.length === 0 ? (

        <div className="rp-empty">

          <img
            src={FoodLoopLogo}
            alt="FoodLoop"
          />

          <h3>No orders found</h3>

          <p>
            Your reservations will appear here.
            Try changing your search or filters.
          </p>

          <button
            className="rp-primary"
            onClick={() => {
              setQuery("");
              setStatus("ALL");
              setRefresh(value => value + 1);
            }}
          >
            Refresh Orders
          </button>

        </div>

      ) : isCafeteria ? (

        /* Cafeteria Management Table */

        <section className="rp-table-panel">

          <div className="rp-table-scroll">

            <table className="rp-table">

              <thead>
                <tr>
                  <th>Food</th>
                  <th>Student</th>
                  <th>Quantity</th>
                  <th>Total</th>
                  <th>Collection Deadline</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>

                {reservations.map(order => (

                  <tr key={order.reservationId}>

                    <td>

                      <div className="rp-table-food">

                        <FoodThumbnail
                          reservation={order}
                        />

                        <div>
                          <strong>
                            {order.foodName}
                          </strong>

                          <small>
                            {order.category}
                          </small>
                        </div>

                      </div>

                    </td>

                    <td>
                      {order.studentName}
                    </td>

                    <td>
                      {order.quantity}
                    </td>

                    <td className="rp-table-price">
                      {formatMoney(
                        order.totalPriceCents
                      )}
                    </td>

                    <td>
                      {formatDate(
                        order.collectionDeadline
                      )}
                    </td>

                    <td>
                      <StatusBadge status={order.status} />
                    </td>

                    <td>

                      {order.status === "RESERVED" ? (

                        <button
                          type="button"
                          className="rp-primary rp-small"
                          onClick={() =>
                            openAction(
                              order,
                              "collect"
                            )
                          }
                        >
                          Confirm Collection
                        </button>

                      ) : (

                        <span className="rp-muted">
                          —
                        </span>

                      )}

                    </td>

                  </tr>

                ))}

              </tbody>

            </table>

          </div>

        </section>

      ) : (

        /* Student Order Cards */

        <section className="rp-order-list">

          {reservations.map(order => (

            <article
              key={order.reservationId}
              className="rp-order-card"
            >

              <div className="rp-card-top">

                <FoodThumbnail reservation={order} />

                <div className="rp-order-info">

                  <h3>{order.foodName}</h3>

                  <div className="rp-location">

                    <Icon name="location" size={15} />

                    <span>
                      {order.cafeteriaName}
                    </span>

                  </div>

                  <p>
                    {order.quantity}
                    {" "}portions ·{" "}
                    {formatMoney(
                      order.reservedUnitPriceCents
                    )}
                    {" "}each
                  </p>

                  <strong className="rp-order-price">
                    {formatMoney(
                      order.totalPriceCents
                    )}
                  </strong>

                </div>

                <StatusBadge status={order.status} />

              </div>

              <div className="rp-order-meta">

                <div>
                  <span>Order ID</span>
                  <strong className="rp-order-id">
                    {order.reservationId.replace(/^R-/, "").slice(0, 8).toUpperCase()}
                  </strong>
                </div>

                <div>
                  <span>Reserved At</span>

                  <strong>
                    {formatDate(order.reservedAt)}
                  </strong>
                </div>

                <div>
                  <span>
                    {order.status === "COLLECTED"
                      ? "Collected At"
                      : "Collection Deadline"}
                  </span>

                  <strong>
                    {formatDate(
                      order.status === "COLLECTED"
                        ? order.collectedAt
                        : order.collectionDeadline
                    )}
                  </strong>
                </div>

                <div>
                  <span>Pickup Location</span>

                  <strong>
                    {order.location ||
                      "Not specified"}
                  </strong>
                </div>

              </div>

              {order.status === "RESERVED" && (

                <footer className="rp-card-footer">

                  <div className="rp-pickup-message">

                    <Icon name="clock" size={17} />

                    <span>
                      Collect before the deadline.
                    </span>

                  </div>

                  <button
                    type="button"
                    className="rp-danger-outline"
                    onClick={() =>
                      openAction(order, "cancel")
                    }
                  >
                    Cancel Reservation
                  </button>

                </footer>

              )}

              {order.status === "COLLECTED" && (

                <footer className="rp-card-footer">

                  <div className="rp-collected-message">
                    <Icon name="check" size={18} />
                    Successfully collected
                  </div>

                  <strong className="rp-savings">
                    Saved {formatMoney(
                      order.moneySavedCents
                    )}
                  </strong>

                </footer>

              )}

            </article>

          ))}

        </section>

      )}

      {/* Confirmation Modal */}
      {selectedOrder && action && (

        <div className="rp-overlay">

          <section
            className="rp-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="rp-dialog-title"
          >

            <div className="rp-modal-icon">

              <Icon
                name={
                  action === "collect"
                    ? "check"
                    : "orders"
                }
                size={30}
              />

            </div>

            <h2 id="rp-dialog-title">

              {action === "collect"
                ? "Confirm Collection?"
                : "Cancel Reservation?"}

            </h2>

            <p>
              {action === "collect"
                ? "Confirm only after the student has collected the food."
                : "Are you sure you want to cancel this food reservation?"}
            </p>

            <div className="rp-confirm-details">

              <FoodThumbnail
                reservation={selectedOrder}
              />

              <div>
                <strong>
                  {selectedOrder.foodName}
                </strong>

                <p>
                  {selectedOrder.quantity}
                  {" "}portions
                </p>

                <strong>
                  {formatMoney(
                    selectedOrder.totalPriceCents
                  )}
                </strong>
              </div>

            </div>

            {actionError && (

              <p className="rp-error" role="alert">
                {actionError}
              </p>

            )}

            <footer className="rp-modal-actions">

              <button
                type="button"
                className="rp-secondary"
                disabled={processing}
                onClick={closeAction}
              >
                Go Back
              </button>

              <button
                type="button"
                className={
                  action === "collect"
                    ? "rp-primary"
                    : "rp-danger"
                }
                disabled={processing}
                onClick={confirmAction}
              >
                {processing
                  ? "Processing..."
                  : action === "collect"
                    ? "Confirm Collection"
                    : "Confirm Cancellation"}
              </button>

            </footer>

          </section>

        </div>

      )}

    </main>
  );
}

export default ReservationPage;