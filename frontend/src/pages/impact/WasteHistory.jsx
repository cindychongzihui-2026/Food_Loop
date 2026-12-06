import { useEffect, useState } from "react";
import { getWasteRecords } from "../../services/impactService.js";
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

    const [records, setRecords] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    const [query, setQuery] = useState("");
    const [category, setCategory] = useState("ALL");
    const [refresh, setRefresh] = useState(0);

    useEffect(() => {

        let cancelled = false;

        async function loadRecords() {

            setLoading(true);
            setError("");

            try {

                const data = await getWasteRecords(token);

                if (!cancelled) {
                    setRecords(data);
                }

            } catch (err) {

                if (!cancelled) {
                    setError(
                        err.message || "Unable to load waste records."
                    );
                }

            } finally {

                if (!cancelled) {
                    setLoading(false);
                }
            }
        }

        loadRecords();

        return () => {
            cancelled = true;
        };

    }, [token, refresh]);

    const categories = [
        ...new Set(
            records.map(record => record.foodCategory)
        )
    ].sort();

    const search = query.trim().toLowerCase();

    const filteredRecords = records
        .filter(record => {

            const matchesCategory =
                category === "ALL" ||
                record.foodCategory === category;

            const matchesSearch =
                record.foodCategory.toLowerCase().includes(search) ||
                record.reason.toLowerCase().includes(search) ||
                record.date.includes(search);

            return matchesCategory && matchesSearch;

        })
        .sort((a, b) => b.date.localeCompare(a.date));

    const totalPortions = records.reduce(
        (total, record) =>
            total + record.leftoverQuantity,
        0
    );

    const totalWaste = records.reduce(
        (total, record) =>
            total + record.wasteKg,
        0
    );

    const statistics = [
        {
            label: "Total Records",
            value: records.length,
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
                            {loading || error ? "—" : item.value}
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
                                : `${filteredRecords.length} records`}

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

                ) : filteredRecords.length === 0 ? (

                    <div className="wp-empty">

                        <img src={FoodLoopLogo} alt="FoodLoop" />

                        <h3>No waste records found</h3>

                        <p>
                            {records.length === 0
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