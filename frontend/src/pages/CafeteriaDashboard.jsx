import { useEffect, useState } from "react";

import {
    getToken,
    getReservationOverview,
} from "../services/api";

import {
    getImpactSummary,
    getWasteRecords,
} from "../services/impactService";

import { NavIcon } from "../components/Navbar";

import "./StudentDashboard.css";
import "./CafeteriaDashboard.css";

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

function foodLabel(order) {
    return order.foodName || `Food ID: ${order.foodId}`;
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

const quickActions = [
    {
        page: "waste-add",
        icon: "waste",
        label: "Record waste",
        description: "Log leftover food",
    },
    {
        page: "waste-history",
        icon: "history",
        label: "Waste history",
        description: "Review waste records",
    },
    {
        page: "ai-advisor",
        icon: "ai",
        label: "AI Advisor",
        description: "Reduce food waste",
    },
    {
        page: "sustainability-report",
        icon: "report",
        label: "Reports",
        description: "Download your report",
    },
];

function CafeteriaDashboard({
    user,
    onNavigate,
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
                const token = getToken();

                const [impact, overview, wasteRecords] =
                    await Promise.all([
                        getImpactSummary(token),
                        getReservationOverview(),
                        getWasteRecords(token),
                    ]);

                if (!cancelled) {
                    setData({
                        impact,
                        overview,
                        wasteRecords,
                    });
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

    const recent =
        overview?.recentReservations || [];

    const nextCollection =
        overview?.nextCollection;

    const wasteRecords =
        data?.wasteRecords || [];

    return (
        <main className="sd-page cd-page">

            {/* Welcome Header */}
            <header className="sd-header">

                <div>
                    <span className="sd-eyebrow">
                        CAFETERIA WORKSPACE
                    </span>

                    <h1>
                        Welcome back, {
                            user?.cafeteriaName
                            || user?.name
                            || "Cafeteria"
                        }!
                    </h1>

                    <p>
                        Manage your collections and
                        reduce campus food waste.
                    </p>
                </div>

                <button
                    type="button"
                    className="sd-primary-button"
                    onClick={() => onNavigate("waste-add")}
                >
                    <NavIcon name="waste" size={18} />
                    Record waste
                </button>

            </header>

            {loading && (
                <div className="sd-message" role="status">
                    Loading your dashboard...
                </div>
            )}

            {error && (
                <div className="sd-error" role="alert">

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

                <section className="cd-stats-grid">

                    <StatCard
                        icon="impact"
                        label="Meals rescued"
                        value={impact.mealsRescued}
                        description="Total portions collected"
                    />

                    <StatCard
                        icon="report"
                        label="Student savings"
                        value={formatMoney(
                            impact.moneySavedCents
                        )}
                        description="Savings from your cafeteria"
                    />

                    <StatCard
                        icon="waste"
                        label="Recorded food waste"
                        value={
                            `${impact.recordedWasteKg.toFixed(2)} kg`
                        }
                        description="Total recorded waste"
                    />

                    <StatCard
                        icon="orders"
                        label="Pending collections"
                        value={overview.activeOrders}
                        description="Awaiting student pickup"
                    />

                </section>

            )}

            {/* Quick Actions */}
            <section className="sd-card">

                <div className="sd-section-heading">
                    <div>
                        <h2>Quick actions</h2>
                        <p>Manage your sustainability activities</p>
                    </div>
                </div>

                <div className="cd-actions-grid">

                    {quickActions.map(action => (

                        <button
                            key={action.page}
                            type="button"
                            className="cd-action"
                            onClick={() =>
                                onNavigate(action.page)
                            }
                        >
                            <span className="sd-stat-icon">
                                <NavIcon
                                    name={action.icon}
                                    size={23}
                                />
                            </span>

                            <div>
                                <strong>{action.label}</strong>
                                <small>{action.description}</small>
                            </div>

                        </button>

                    ))}

                </div>

            </section>

            {!loading && !error && data && (
                <>

                    {/* Reservations & Next Collection */}
                    <section className="sd-middle-grid">

                        <article className="sd-card">

                            <div className="sd-section-heading">

                                <div>
                                    <h2>Recent reservations</h2>
                                    <p>Latest student orders</p>
                                </div>

                                <button
                                    type="button"
                                    className="sd-text-button"
                                    onClick={() =>
                                        onNavigate("reservations")
                                    }
                                >
                                    View all
                                </button>

                            </div>

                            {recent.length === 0 ? (

                                <div className="sd-empty">
                                    <h3>No reservations yet</h3>

                                    <p>
                                        Student orders will
                                        appear here.
                                    </p>
                                </div>

                            ) : (

                                <div className="cd-order-list">

                                    {recent.map(order => (

                                        <div
                                            key={order.reservationId}
                                            className="cd-order-row"
                                        >

                                            <span className="sd-stat-icon">
                                                <NavIcon name="orders" />
                                            </span>

                                            <div className="cd-order-details">

                                                <strong>
                                                    {foodLabel(order)}
                                                </strong>

                                                <small>
                                                    {order.quantity} portion(s)
                                                    {" · "}
                                                    {formatMoney(
                                                        order.totalPriceCents
                                                    )}
                                                </small>

                                            </div>

                                            <span
                                                className={`sd-status ${order.status.toLowerCase()
                                                    }`}
                                            >
                                                {order.status}
                                            </span>

                                        </div>

                                    ))}

                                </div>

                            )}

                        </article>

                        {/* Next collection */}
                        <article className="sd-card">

                            <div className="sd-section-heading">
                                <div>
                                    <h2>Next collection</h2>
                                    <p>Upcoming student pickup</p>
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
                                        {nextCollection.quantity}
                                        {" "}portion(s)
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
                                        onClick={() =>
                                            onNavigate("reservations")
                                        }
                                    >
                                        Manage reservations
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

                                    <h3>No upcoming collections</h3>

                                    <p>
                                        Pending food pickups
                                        will appear here.
                                    </p>

                                </div>

                            )}

                        </article>

                    </section>

                    {/* Waste Records */}
                    <section className="sd-card">

                        <div className="sd-section-heading">

                            <div>
                                <h2>Food waste records</h2>

                                <p>
                                    Track your cafeteria's leftover food
                                </p>
                            </div>

                            <button
                                type="button"
                                className="sd-text-button"
                                onClick={() =>
                                    onNavigate("waste-history")
                                }
                            >
                                View history
                            </button>

                        </div>

                        {wasteRecords.length === 0 ? (

                            <div className="sd-empty">

                                <h3>No waste records yet</h3>

                                <p>
                                    Start recording leftovers
                                    to monitor your food waste.
                                </p>

                                <button
                                    type="button"
                                    className="sd-primary-button"
                                    onClick={() =>
                                        onNavigate("waste-add")
                                    }
                                >
                                    Add waste record
                                </button>

                            </div>

                        ) : (

                            <div className="sd-table-wrapper cd-waste-table">

                                <table className="sd-table">

                                    <thead>
                                        <tr>
                                            <th>Date</th>
                                            <th>Category</th>
                                            <th>Portions</th>
                                            <th>Weight</th>
                                            <th>Reason</th>
                                        </tr>
                                    </thead>

                                    <tbody>

                                        {wasteRecords.map(record => (

                                            <tr key={record.recordId}>

                                                <td>{record.date}</td>

                                                <td>
                                                    <strong>
                                                        {record.foodCategory}
                                                    </strong>
                                                </td>

                                                <td>
                                                    {record.leftoverQuantity}
                                                </td>

                                                <td>
                                                    {record.wasteKg} kg
                                                </td>

                                                <td>
                                                    {record.reason}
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
                        Turn surplus food into positive impact.
                    </h3>

                    <p>
                        Record leftovers regularly and make
                        surplus meals available to students.
                    </p>
                </div>

            </section>

        </main>
    );
}

export default CafeteriaDashboard;