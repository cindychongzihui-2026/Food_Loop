import { useEffect, useState } from "react";
import { getWasteOverview } from "../../services/impactService.js";
import { ImpactIcon } from "./StudentImpact.jsx";

import FoodLoopLogo from "../../assets/foodloop-logo.png";

import "./WastePage.css";

export default function WasteHistory({ token }) {

    if (!token) {
        return <p>Sign in to view waste history.</p>;
    }

    return (
        <WasteHistoryList key={token} token={token} />
    );
}

function WasteHistoryList({ token }) {

    const [overview, setOverview] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    const [query, setQuery] = useState("");
    const [category, setCategory] = useState("ALL");
    const [refresh, setRefresh] = useState(0);

    useEffect(() => {

        let cancelled = false;

        setLoading(true);
        setError("");

        async function loadRecords() {

            try {

                const data = await getWasteOverview(
                    token,
                    query,
                    category
                );

                if (!cancelled) {

                    setOverview(data);
                }

            } catch (err) {

                if (!cancelled) {

                    setError(
                        err.message ||
                        "Unable to load waste records."
                    );
                }

            } finally {

                if (!cancelled) {

                    setLoading(false);
                }
            }
        }

        const timer = setTimeout(loadRecords, 300);

        return () => {

            cancelled = true;

            clearTimeout(timer);
        };

    }, [token, query, category, refresh]);
    const categories = overview?.categories ?? [];

    const filteredRecords = overview?.records ?? [];

    const totalRecords = overview?.totalRecords ?? 0;

    const filteredCount = overview?.filteredCount ?? 0;

    const totalPortions = overview?.totalPortions ?? 0;

    const totalWaste = overview?.totalWasteKg ?? 0;

    const statistics = [
        {
            label: "Total Records",
            value: totalRecords,
            icon: "leaf"
        },
        {
            label: "Leftover Portions",
            value: totalPortions,
            icon: "food"
        },
        {
            label: "Recorded Waste",
            value: `${totalWaste.toFixed(2)} kg`,
            icon: "waste"
        }
    ];

    return (
        <main className="wp-page">

            <header className="wp-heading wp-heading-row">

                <div>

                    <h1>Waste History</h1>

                    <p>
                        Monitor and review your cafeteria's
                        recorded food waste.
                    </p>

                </div>

                <button
                    type="button"
                    className="wp-refresh"
                    aria-label="Refresh waste history"
                    disabled={loading}
                    onClick={() =>
                        setRefresh(value => value + 1)
                    }
                >
                    <ImpactIcon name="refresh" size={21} />
                </button>

            </header>

            <section className="wp-stats">

                {statistics.map(item => (

                    <article
                        className="wp-stat"
                        key={item.label}
                    >

                        <div className="wp-stat-icon">
                            <ImpactIcon name={item.icon} />
                        </div>

                        <span>{item.label}</span>

                        <strong>
                            {!overview || error ? "—" : item.value}
                        </strong>

                    </article>

                ))}

            </section>

            <section className="wp-toolbar">

                <input
                    type="search"
                    aria-label="Search waste records"
                    placeholder="Search waste records..."
                    value={query}
                    onChange={event =>
                        setQuery(event.target.value)
                    }
                />

                <select
                    aria-label="Filter by food category"
                    value={category}
                    onChange={event =>
                        setCategory(event.target.value)
                    }
                >

                    <option value="ALL">
                        All Categories
                    </option>

                    {categories.map(item => (
                        <option key={item} value={item}>
                            {item}
                        </option>
                    ))}

                </select>

                <button
                    type="button"
                    className="wp-secondary"
                    onClick={() => {
                        setQuery("");
                        setCategory("ALL");
                    }}
                >
                    Clear Filters
                </button>

            </section>

            <section className="wp-panel">

                <div className="wp-panel-heading wp-heading-row">

                    <h2>Waste Records</h2>

                    <span className="wp-result-count">

                        {loading
                            ? "Loading..."
                            : error
                                ? "Unavailable"
                                : `${filteredCount} records`}

                    </span>

                </div>

                {loading ? (

                    <div className="wp-empty">
                        Loading waste records...
                    </div>

                ) : error ? (

                    <div className="wp-empty" role="alert">

                        <h3>Unable to load waste records</h3>

                        <p>{error}</p>

                        <button
                            className="wp-primary"
                            onClick={() =>
                                setRefresh(value => value + 1)
                            }
                        >
                            Try Again
                        </button>

                    </div>

                ) : filteredCount === 0 ? (

                    <div className="wp-empty">

                        <img src={FoodLoopLogo} alt="FoodLoop" />

                        <h3>No waste records found</h3>

                        <p>
                            {totalRecords === 0
                                ? "Your recorded food waste will appear here."
                                : "Try changing your search or filters."}
                        </p>

                    </div>

                ) : (

                    <div className="wp-table-scroll">

                        <table className="wp-table">

                            <thead>
                                <tr>
                                    <th scope="col">Date</th>
                                    <th scope="col">Category</th>
                                    <th scope="col">Portions</th>
                                    <th scope="col">Weight</th>
                                    <th scope="col">Reason</th>
                                </tr>
                            </thead>

                            <tbody>

                                {filteredRecords.map(record => (

                                    <tr key={record.recordId}>

                                        <td>{record.date}</td>

                                        <td>
                                            <span className="wp-category">
                                                {record.foodCategory}
                                            </span>
                                        </td>

                                        <td>
                                            {record.leftoverQuantity}
                                        </td>

                                        <td className="wp-weight">
                                            {record.wasteKg.toFixed(2)} kg
                                        </td>

                                        <td className="wp-reason">
                                            {record.reason}
                                        </td>

                                    </tr>

                                ))}

                            </tbody>

                        </table>

                    </div>

                )}

            </section>

            <p className="wp-footnote">
                Statistics represent all recorded waste,
                regardless of the selected search filters.
            </p>

        </main>
    );
}