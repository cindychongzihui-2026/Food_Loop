import { useEffect, useState } from "react";

import {
    getToken,
    getReservationOverview,
} from "../services/api";

import {
    getImpactSummary,
} from "../services/impactService";

import { NavIcon } from "../components/Navbar";

import "./StudentDashboard.css";

const currency = new Intl.NumberFormat("en-MY", {
    style: "currency",
    currency: "MYR",
});

function formatMoney(cents) {
    return currency.format(cents / 100);
}

function formatDate(value) {
    if (!value) return "-";

    return new Date(value.slice(0, 19))
        .toLocaleString("en-MY", {
            day: "numeric",
            month: "short",
            hour: "numeric",
            minute: "2-digit",
        });
}

function formatDay(value) {
    return new Date(`${value}T00:00:00`)
        .toLocaleDateString("en-MY", {
            weekday: "short",
        });
}

function foodLabel(reservation) {
    return reservation.foodName
        || `Food ID: ${reservation.foodId}`;
}

function StatCard({ icon, label, value, description }) {
    return (
        <article className="sd-stat-card">
            <div className="sd-stat-heading">
                <span className="sd-stat-icon">
                    <NavIcon name={icon} size={22} />
                </span>

                <span>{label}</span>
            </div>

            <h2>{value}</h2>

            <p>{description}</p>
        </article>
    );
}

function StudentDashboard({
    user,
    onViewReservations,
    onViewImpact,
}) {
    const [data, setData] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [refresh, setRefresh] = useState(0);

    useEffect(() => {
        let cancelled = false;

        async function loadDashboard() {
            setLoading(true);
            setError("");

            try {
                const [impact, overview] = await Promise.all([
                    getImpactSummary(getToken()),
                    getReservationOverview(),
                ]);

                if (!cancelled) {
                    setData({ impact, overview });
                }

            } catch (error) {
                if (!cancelled) {
                    setData(null);
                    setError(error.message);
                }

            } finally {
                if (!cancelled) {
                    setLoading(false);
                }
            }
        }

        loadDashboard();

        return () => {
            cancelled = true;
        };

    }, [refresh, user?.userId]);

    const impact = data?.impact;
    const overview = data?.overview;

    const weekly = overview?.weekly || [];

    const recent = overview?.recentReservations || [];

    const nextCollection = overview?.nextCollection;

    // Only controls the visual height of chart bars.
    // All statistics are calculated by Java.
    const chartMax = Math.max(
        1,
        ...weekly.map(day => day.mealsRescued)
    );

    return (
        <main className="sd-page">

            {/* Welcome Header */}
            <header className="sd-header">
                <div>
                    <span className="sd-eyebrow">
                        STUDENT WORKSPACE
                    </span>

                    <h1>
                        Welcome back, {user?.name || "Student"}!
                    </h1>

                    <p>
                        Small actions. A greener campus.
                    </p>
                </div>

                <button
                    type="button"
                    className="sd-primary-button"
                    onClick={onViewReservations}
                >
                    <NavIcon name="orders" size={18} />
                    My orders
                </button>
            </header>

            {loading && (
                <div
                    className="sd-message"
                    role="status"
                >
                    Loading your dashboard...
                </div>
            )}

            {error && (
                <div
                    className="sd-error"
                    role="alert"
                >
                    <p>{error}</p>

                    <button
                        type="button"
                        onClick={() => setRefresh(n => n + 1)}
                    >
                        Try again
                    </button>
                </div>
            )}

            {!loading && !error && data && (
                <>

                    {/* Overview Statistics */}
                    <section className="sd-stats-grid">

                        <StatCard
                            icon="impact"
                            label="Meals rescued"
                            value={impact.mealsRescued}
                            description="Total portions collected"
                        />

                        <StatCard
                            icon="report"
                            label="Money saved"
                            value={formatMoney(
                                impact.moneySavedCents
                            )}
                            description="Your total savings"
                        />

                        <StatCard
                            icon="orders"
                            label="Active orders"
                            value={overview.activeOrders}
                            description="Awaiting collection"
                        />

                    </section>

                    {/* Weekly Chart and Next Collection */}
                    <section className="sd-middle-grid">

                        <article className="sd-card">

                            <div className="sd-section-heading">
                                <div>
                                    <h2>Your weekly impact</h2>

                                    <p>
                                        Meals rescued in the last 7 days
                                    </p>
                                </div>

                                <button
                                    type="button"
                                    className="sd-text-button"
                                    onClick={onViewImpact}
                                >
                                    View impact
                                </button>
                            </div>

                            <div className="sd-chart">

                                {weekly.map(day => (
                                    <div
                                        className="sd-chart-column"
                                        key={day.date}
                                    >
                                        <div className="sd-bar-track">

                                            <div
                                                className="sd-chart-bar"
                                                style={{
                                                    height: `${day.mealsRescued
                                                        / chartMax * 100
                                                        }%`,
                                                }}
                                            >
                                                <span>
                                                    {day.mealsRescued}
                                                </span>
                                            </div>

                                        </div>

                                        <span className="sd-chart-day">
                                            {formatDay(day.date)}
                                        </span>
                                    </div>
                                ))}

                            </div>

                        </article>

                        <article className="sd-card sd-collection-card">

                            <div className="sd-section-heading">
                                <div>
                                    <h2>Next collection</h2>
                                    <p>Your upcoming food pickup</p>
                                </div>
                            </div>

                            {nextCollection ? (
                                <div className="sd-next-order">

                                    <span className="sd-status reserved">
                                        Awaiting collection
                                    </span>

                                    <h3>
                                        {foodLabel(nextCollection)}
                                    </h3>

                                    <p>
                                        {nextCollection.quantity} portion(s)
                                    </p>

                                    <span className="sd-deadline">
                                        Collect before
                                    </span>

                                    <strong>
                                        {formatDate(
                                            nextCollection.collectionDeadline
                                        )}
                                    </strong>

                                    <button
                                        type="button"
                                        className="sd-primary-button"
                                        onClick={onViewReservations}
                                    >
                                        View reservation
                                    </button>

                                </div>
                            ) : (
                                <div className="sd-empty">

                                    <span className="sd-empty-icon">
                                        <NavIcon
                                            name="orders"
                                            size={32}
                                        />
                                    </span>

                                    <h3>No upcoming orders</h3>

                                    <p>
                                        Your next food collection
                                        will appear here.
                                    </p>

                                </div>
                            )}

                        </article>

                    </section>

                    {/* Recent Reservations */}
                    <section className="sd-card">

                        <div className="sd-section-heading">

                            <div>
                                <h2>Recent reservations</h2>

                                <p>
                                    Keep track of your latest orders
                                </p>
                            </div>

                            <button
                                type="button"
                                className="sd-text-button"
                                onClick={onViewReservations}
                            >
                                View all
                            </button>

                        </div>

                        {recent.length === 0 ? (

                            <div className="sd-empty">
                                <h3>No reservations yet</h3>

                                <p>
                                    Your reservation history
                                    will appear here.
                                </p>
                            </div>

                        ) : (

                            <div className="sd-table-wrapper">

                                <table className="sd-table">
                                    <thead>
                                        <tr>
                                            <th>Food</th>
                                            <th>Quantity</th>
                                            <th>Total</th>
                                            <th>Reserved on</th>
                                            <th>Status</th>
                                        </tr>
                                    </thead>

                                    <tbody>

                                        {recent.map(order => (
                                            <tr key={order.reservationId}>

                                                <td>
                                                    <strong className="sd-food-name">
                                                        {foodLabel(order)}
                                                    </strong>
                                                </td>

                                                <td>{order.quantity}</td>

                                                <td>
                                                    {formatMoney(
                                                        order.totalPriceCents
                                                    )}
                                                </td>

                                                <td>
                                                    {formatDate(
                                                        order.reservedAt
                                                    )}
                                                </td>

                                                <td>
                                                    <span
                                                        className={`sd-status ${order.status.toLowerCase()
                                                            }`}
                                                    >
                                                        {order.status}
                                                    </span>
                                                </td>

                                            </tr>
                                        ))}

                                    </tbody>
                                </table>

                            </div>

                        )}

                    </section>

                </>
            )}

            {/* Sustainability Tip */}
            <section className="sd-tip">

                <span className="sd-tip-icon">
                    <NavIcon name="leaf" size={28} />
                </span>

                <div>
                    <h3>
                        Every meal rescued makes a difference.
                    </h3>

                    <p>
                        Reserve only what you need and collect
                        your meals on time to help reduce campus
                        food waste.
                    </p>
                </div>

            </section>

        </main>
    );
}

export default StudentDashboard;