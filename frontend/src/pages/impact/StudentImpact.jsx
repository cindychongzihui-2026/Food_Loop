import { useEffect, useState } from "react";

import { getImpactSummary } from "../../services/impactService.js";

import SustainBanner from "../../assets/sustainbanner.svg";

import SDG12Logo from "../../assets/sdg12.webp";

import "./ImpactPage.css";

const ringgit = new Intl.NumberFormat("en-MY", {
    style: "currency",
    currency: "MYR"
});

export function ImpactIcon({ name, size = 24 }) {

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

            {name === "food" && (
                <>
                    <path d="M4 3v7a3 3 0 0 0 6 0V3M7 3v18" />
                    <path d="M18 3c-3 3-4 6-4 10h4v8M18 3v10" />
                </>
            )}

            {name === "wallet" && (
                <>
                    <rect x="3" y="5" width="18" height="15" rx="2" />
                    <path d="M3 9h18M16 13h5v4h-5z" />
                </>
            )}

            {name === "leaf" && (
                <>
                    <path d="M20 4C8 3 3 9 5 15c2 7 15 7 15-11Z" />
                    <path d="M4 21 15 10" />
                </>
            )}

            {name === "waste" && (
                <>
                    <path d="M3 6h18M9 6V3h6v3" />
                    <path d="m5 6 1 15h12l1-15" />
                    <path d="M10 10v7M14 10v7" />
                </>
            )}

            {name === "refresh" && (
                <>
                    <path d="M20 8a9 9 0 1 0 1 7" />
                    <path d="M20 3v5h-5" />
                </>
            )}

            {name === "globe" && (
                <>
                    <circle cx="12" cy="12" r="9" />
                    <ellipse cx="12" cy="12" rx="4" ry="9" />
                    <path d="M3 12h18" />
                </>
            )}

        </svg>
    );
}

function ImpactCard({
    icon,
    label,
    value,
    description,
    color = "green"
}) {

    return (
        <article className="ip-stat-card">

            <div className={`ip-stat-icon ${color}`}>
                <ImpactIcon name={icon} />
            </div>

            <span className="ip-stat-label">
                {label}
            </span>

            <strong className="ip-stat-value">
                {value}
            </strong>

            <p>{description}</p>

        </article>
    );
}

export default function StudentImpact({
    token,
    role = "STUDENT",
    showWaste = false
}) {

    if (!token) {
        return <p>Sign in to view your impact.</p>;
    }

    return (
        <ImpactDashboard
            key={`${token}-${role}`}
            token={token}
            role={role}
            showWaste={showWaste}
        />
    );
}

function ImpactDashboard({
    token,
    role,
    showWaste
}) {

    const [summary, setSummary] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [refresh, setRefresh] = useState(0);

    const isStudent = role === "STUDENT";
    const isAdmin = role === "ADMIN";

    useEffect(() => {

        let cancelled = false;

        async function loadImpact() {

            setLoading(true);
            setError("");

            try {

                const result =
                    await getImpactSummary(token);

                if (!cancelled) {
                    setSummary(result);
                }

            } catch (err) {

                if (!cancelled) {
                    setError(
                        err.message ||
                        "Unable to load sustainability impact."
                    );
                }

            } finally {

                if (!cancelled) {
                    setLoading(false);
                }
            }
        }

        loadImpact();

        return () => {
            cancelled = true;
        };

    }, [token, refresh]);

    const heading = isStudent
        ? "My Impact"
        : isAdmin
            ? "System Impact"
            : "Sustainability Impact";

    return (
        <main className="ip-page">

            <header className="ip-heading">

                <div>
                    <h1>{heading}</h1>

                    <p>
                        {isStudent
                            ? "Every meal rescued makes a difference."
                            : isAdmin
                                ? "Monitor sustainability across FoodLoop."
                                : "Track your cafeteria's sustainability contribution."}
                    </p>
                </div>

                <button
                    type="button"
                    className="ip-refresh"
                    aria-label="Refresh impact"
                    disabled={loading}
                    onClick={() =>
                        setRefresh(value => value + 1)
                    }
                >
                    <ImpactIcon name="refresh" size={21} />
                </button>

            </header>

            <section className="ip-hero">
                <img
                    src={SustainBanner}
                    alt="FoodLoop Sustainability Impact"
                    className="ip-banner-image"
                />
            </section>

            {error ? (

                <section className="ip-message" role="alert">

                    <h3>Unable to load impact</h3>

                    <p>{error}</p>

                    <button
                        type="button"
                        onClick={() =>
                            setRefresh(value => value + 1)
                        }
                    >
                        Try Again
                    </button>

                </section>

            ) : loading ? (

                <section className="ip-message">
                    Loading sustainability impact...
                </section>

            ) : summary && (

                <section
                    className={`ip-stats ${showWaste ? "three-columns" : ""
                        }`}
                >

                    <ImpactCard
                        icon="food"
                        label="Meals rescued"
                        value={summary.mealsRescued.toLocaleString()}
                        description="Portions successfully collected"
                    />

                    <ImpactCard
                        icon="wallet"
                        color="orange"
                        label={
                            isStudent
                                ? "Money saved"
                                : "Student savings"
                        }
                        value={ringgit.format(
                            summary.moneySavedCents / 100
                        )}
                        description="Savings on collected meals"
                    />

                    {showWaste && (

                        <ImpactCard
                            icon="waste"
                            color="blue"
                            label="Recorded food waste"
                            value={
                                Number.isFinite(summary.recordedWasteKg)
                                    ? `${summary.recordedWasteKg.toFixed(2)} kg`
                                    : "Unavailable"
                            }
                            description="Total waste recorded"
                        />

                    )}

                </section>

            )}

            <section className="ip-contribution">

                <h2>Your contribution matters</h2>

                <div className="ip-contribution-grid">

                    <article>

                        <div className="ip-stat-icon green">
                            <ImpactIcon name="food" />
                        </div>

                        <h3>Reduce food waste</h3>

                        <p>
                            Give surplus food a second chance
                            through responsible food collection.
                        </p>

                    </article>

                    <article>

                        <div className="ip-stat-icon orange">
                            <ImpactIcon name="wallet" />
                        </div>

                        <h3>Support affordable meals</h3>

                        <p>
                            Make surplus food more accessible
                            to the campus community.
                        </p>

                    </article>

                    <article>

                        <div className="ip-stat-icon green">
                            <ImpactIcon name="leaf" />
                        </div>

                        <h3>Build sustainable habits</h3>

                        <p>
                            Encourage responsible consumption
                            and reduce unnecessary waste.
                        </p>

                    </article>

                </div>

            </section>

            <section className="ip-sdg">

                <img
                    src={SDG12Logo}
                    alt="SDG 12 Responsible Consumption and Production"
                    className="ip-sdg-logo"
                />

                <div>

                    <span>OUR SUSTAINABILITY GOAL</span>

                    <h3>
                        SDG 12: Responsible Consumption
                        and Production
                    </h3>

                    <p>
                        FoodLoop supports more sustainable
                        food consumption within Universiti Malaya.
                    </p>

                </div>

            </section>

            <p className="ip-footnote">
                Meals rescued and money saved are calculated
                from successfully collected reservations only.
                {showWaste &&
                    " Recorded waste is reported separately and does not represent waste avoided."}
            </p>

        </main>
    );
}