import { useState } from "react";
import "./ReservationPage.css";

function ReservationPage({
  reservations = [],
  role = "STUDENT",
  onCancel,
  onCollect
}) {

  const [filter, setFilter] = useState("ALL");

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

        {filteredReservations.length === 0 ? (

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
                      disabled={!onCancel}
                      onClick={() =>
                        onCancel(reservation.reservationId)
                      }
                    >
                      Cancel Reservation
                    </button>
                  )}

                  {role === "CAFETERIA" && (
                    <button
                      className="collect-button"
                      disabled={!onCollect}
                      onClick={() =>
                        onCollect(reservation.reservationId)
                      }
                    >
                      Confirm Collection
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