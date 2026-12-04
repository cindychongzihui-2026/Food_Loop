import { useState, useEffect } from "react";
import {
  getReservations,
  collectReservation,
  cancelReservation
} from "../../services/api";
import "./ReservationPage.css";

function ReservationPage({
  role = "STUDENT",
  onBack
}) {

  const [filter, setFilter] = useState("ALL");
  const [reservations, setReservations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [collectingId, setCollectingId] = useState(null);
  const [cancellingId, setCancellingId] = useState(null);
  async function loadReservations() {
    setLoading(true);
    setError("");

    try {
      const data = await getReservations();
      setReservations(data);
    } catch (error) {
      setError(error.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadReservations();
  }, []);

  async function handleCollect(reservationId) {
    if (collectingId !== null) {
      return;
    }

    setError("");
    setSuccess("");
    setCollectingId(reservationId);

    try {
      await collectReservation(reservationId);

      setSuccess("Collection confirmed successfully.");

      await loadReservations();

    } catch (error) {
      setError(error.message);
    } finally {
      setCollectingId(null);
    }
  }

  async function handleCancel(reservationId) {

    if (cancellingId !== null) {
      return;
    }

    const confirmed = window.confirm(
      "Are you sure you want to cancel this reservation?"
    );

    if (!confirmed) {
      return;
    }

    setError("");
    setSuccess("");
    setCancellingId(reservationId);

    try {

      await cancelReservation(reservationId);

      setSuccess("Reservation cancelled successfully.");

      await loadReservations();

    } catch (error) {

      setError(error.message);

    } finally {

      setCancellingId(null);
    }
  }

  const statuses = [
    "ALL",
    "RESERVED",
    "COLLECTED",
    "CANCELLED",
    "EXPIRED"
  ];

  const filteredReservations = reservations.filter(
    reservation =>
      filter === "ALL" || reservation.status === filter
  );

  return (
    <div className="reservation-page">

      <button onClick={onBack}>
        ← Back to Dashboard
      </button>

      {loading && (
        <p>Loading reservations...</p>
      )}

      {error && (
        <p style={{ color: "red" }}>
          {error}
        </p>
      )}

      {success && (
        <p style={{ color: "green" }}>
          {success}
        </p>
      )}

      <h1>
        {role === "CAFETERIA"
          ? "Incoming Reservations"
          : "My Reservations"}
      </h1>

      <p className="reservation-subtitle">
        Manage food reservations and collection.
      </p>

      <div className="reservation-summary">

        <div className="summary-card">
          <p>Total Reservations</p>
          <h2>{reservations.length}</h2>
        </div>

        <div className="summary-card">
          <p>Active Reservations</p>
          <h2>
            {reservations.filter(
              r => r.status === "RESERVED"
            ).length}
          </h2>
        </div>

        <div className="summary-card">
          <p>Collected</p>
          <h2>
            {reservations.filter(
              r => r.status === "COLLECTED"
            ).length}
          </h2>
        </div>

      </div>

      <div className="reservation-filters">

        {statuses.map(status => (
          <button
            key={status}
            className={
              filter === status ? "filter-active" : ""
            }
            onClick={() => setFilter(status)}
          >
            {status}
          </button>
        ))}

      </div>

      <div className="reservation-list">

        {loading ? null : error && reservations.length === 0 ? null : filteredReservations.length === 0 ? (

          <div className="reservation-empty">
            <h3>No reservations found</h3>
            <p>Your reservations will appear here.</p>
          </div>

        ) : (

          filteredReservations.map(reservation => (

            <div
              className="reservation-card"
              key={reservation.reservationId}
            >

              <div className="reservation-card-header">

                <h3>
                  {reservation.foodName ||
                    reservation.foodId}
                </h3>

                <span className={
                  "reservation-status " +
                  reservation.status.toLowerCase()
                }>
                  {reservation.status}
                </span>

              </div>

              <p>
                Reservation ID: {reservation.reservationId}
              </p>

              <p>
                Quantity: {reservation.quantity}
              </p>

              <p className="reservation-price">
                Total: RM {
                  (reservation.totalPriceCents / 100)
                    .toFixed(2)
                }
              </p>

              <p>
                Collection deadline: {
                  new Date(
                    reservation.collectionDeadline
                  ).toLocaleString()
                }
              </p>

              {reservation.status === "RESERVED" && (

                <div className="reservation-actions">

                  {role === "STUDENT" && (
                    <button
                      className="cancel-button"
                      disabled={cancellingId !== null}
                      onClick={() =>
                        handleCancel(reservation.reservationId)
                      }
                    >
                      {cancellingId === reservation.reservationId
                        ? "Cancelling..."
                        : "Cancel Reservation"}
                    </button>
                  )}

                  {role === "CAFETERIA" && (
                    <button
                      className="collect-button"
                      disabled={collectingId !== null}
                      onClick={() =>
                        handleCollect(reservation.reservationId)
                      }
                    >
                      {collectingId === reservation.reservationId
                        ? "Confirming..."
                        : "Confirm Collection"}
                    </button>
                  )}

                </div>

              )}

            </div>

          ))

        )}

      </div>

    </div>
  );
}

export default ReservationPage;