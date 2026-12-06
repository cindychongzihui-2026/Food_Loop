import { useEffect, useState } from "react";

import {
    generateRecommendations
} from "../../services/aiService.js";

import {
    getReportAnalytics
} from "../../services/impactService.js";

import GeminiLogo from "../../assets/geminilogo.png";

import "./AIAdvisor.css";

export default function AIAdvisor({ token }) {

    if (!token) {
        return <p>Sign in to use the AI advisor.</p>;
    }

    return <AdvisorDashboard key={token} token={token} />;
}

function AdvisorDashboard({ token }) {

    const [overview, setOverview] = useState(null);

    const [overviewLoading, setOverviewLoading] =
        useState(true);

    const [overviewError, setOverviewError] =
        useState("");

    const [advice, setAdvice] = useState("");

    const [error, setError] = useState("");

    const [loading, setLoading] = useState(false);

    const [copyStatus, setCopyStatus] = useState("");

    const [refresh, setRefresh] = useState(0);

    // Load real waste statistics from Java Backend

    useEffect(() => {

        let cancelled = false;

        async function loadOverview() {

            setOverviewLoading(true);
            setOverviewError("");
            setOverview(null);

            try {

                const result = await getReportAnalytics(
                    token,
                    "ALL"
                );

                if (!cancelled) {
                    setOverview(result);
                }

            } catch (err) {

                if (!cancelled) {
                    setOverviewError(err.message);
                }

            } finally {

                if (!cancelled) {
                    setOverviewLoading(false);
                }
            }
        }

        loadOverview();

        return () => {
            cancelled = true;
        };

    }, [token, refresh]);

    // Generate real AI recommendations

    async function handleGenerate() {

        if (loading) return;

        setLoading(true);
        setAdvice("");
        setError("");
        setCopyStatus("");

        try {

            const result =
                await generateRecommendations(token);

            setAdvice(result);

        } catch (err) {

            setError(err.message);

        } finally {

            setLoading(false);
        }
    }

    // Copy AI recommendations

    async function handleCopy() {

        try {

            await navigator.clipboard.writeText(advice);

            setCopyStatus("Copied!");

        } catch {

            setCopyStatus(
                "Unable to copy. Please select the text manually."
            );
        }
    }

    return (

        <main className="ai-page">

            {/* Page heading */}

            <header className="ai-heading">

                <div>

                    <h1>AI Sustainability Advisor</h1>

                    <p>
                        Smart insights for a more sustainable campus
                    </p>

                </div>

                <div className="ai-powered">

                    <span>Powered by</span>

                    <img
                        src={GeminiLogo}
                        alt="Gemini"
                    />

                </div>

            </header>

            {/* Introduction without banner background */}

            <section className="ai-intro">

                <div className="ai-eyebrow">

                    <AdvisorIcon name="sparkles" />

                    INTELLIGENT WASTE MANAGEMENT

                </div>

                <h2>
                    Small changes.
                    <br />
                    Greater impact.
                </h2>

                <p>
                    Transform your cafeteria's food waste data
                    into practical sustainability recommendations
                    with the help of artificial intelligence.
                </p>

            </section>

            {/* Waste overview */}

            <section className="ai-overview">

                <div className="ai-section-heading">

                    <div>

                        <h2>Your Waste Overview</h2>

                        <p>
                            All-time recorded waste statistics
                        </p>

                    </div>

                    <button
                        className="ai-secondary"
                        disabled={overviewLoading || loading}
                        onClick={() => {

                            setAdvice("");
                            setError("");
                            setCopyStatus("");

                            setRefresh(value => value + 1);
                        }}
                    >

                        <AdvisorIcon name="refresh" />

                        Refresh

                    </button>

                </div>

                {overviewError && (

                    <div className="ai-error" role="alert">

                        {overviewError}

                    </div>

                )}

                <div className="ai-stats">

                    <StatCard
                        icon="records"
                        label="Waste Records"
                        value={
                            overviewLoading
                                ? "..."
                                : overview?.totalWasteRecords ?? "—"
                        }
                        note="Recorded waste entries"
                    />

                    <StatCard
                        icon="food"
                        label="Leftover Portions"
                        value={
                            overviewLoading
                                ? "..."
                                : overview?.leftoverPortions ?? "—"
                        }
                        note="Total leftover portions"
                    />

                    <StatCard
                        icon="waste"
                        label="Recorded Waste"
                        value={
                            overviewLoading
                                ? "..."
                                : overview
                                    ? `${overview.recordedWasteKg.toFixed(2)} kg`
                                    : "—"
                        }
                        note="Total recorded food waste"
                    />

                </div>

            </section>

            {/* Generate recommendations */}

            <section className="ai-panel">

                <div className="ai-panel-heading">

                    <div className="ai-icon-box">

                        <AdvisorIcon name="sparkles" />

                    </div>

                    <div>

                        <h2>
                            Generate Sustainability Insights
                        </h2>

                        <p>
                            Turn recorded waste statistics into
                            actionable recommendations.
                        </p>

                    </div>

                </div>

                <div className="ai-workflow">

                    <WorkflowStep
                        icon="database"
                        title="Waste Data"
                        description="Recorded statistics"
                    />

                    <div className="ai-arrow">

                        <AdvisorIcon name="arrow" />

                    </div>

                    <WorkflowStep
                        icon="sparkles"
                        title="Gemini AI"
                        description="AI-powered suggestions"
                    />

                    <div className="ai-arrow">

                        <AdvisorIcon name="arrow" />

                    </div>

                    <WorkflowStep
                        icon="checklist"
                        title="Action Plan"
                        description="Practical recommendations"
                    />

                </div>

                {overview && overview.totalWasteRecords === 0 && (

                    <div className="ai-notice">

                        <AdvisorIcon name="info" />

                        <span>
                            No waste records yet. Add a waste
                            record before requesting AI recommendations.
                        </span>

                    </div>

                )}

                <button
                    className="ai-generate"
                    disabled={
                        loading ||
                        overviewLoading ||
                        !overview ||
                        overview.totalWasteRecords === 0
                    }
                    onClick={handleGenerate}
                >

                    {loading ? (

                        <>

                            <span className="ai-spinner" />

                            Generating Recommendations...

                        </>

                    ) : (

                        <>

                            <AdvisorIcon name="sparkles" />

                            {advice
                                ? "Regenerate AI Recommendations"
                                : "Generate AI Recommendations"}

                        </>

                    )}

                </button>

                <p className="ai-generate-note">

                    AI recommendations are based on all-time
                    waste statistics.

                </p>

            </section>

            {/* AI recommendation result */}

            <section
                className="ai-panel ai-result-panel"
                aria-busy={loading}
            >

                <div className="ai-section-heading">

                    <div className="ai-result-heading">

                        <div className="ai-icon-box">

                            <AdvisorIcon name="checklist" />

                        </div>

                        <div>

                            <h2>AI Recommendations</h2>

                            <p>
                                Practical actions for your cafeteria
                            </p>

                        </div>

                    </div>

                    {advice && !loading && (

                        <button
                            className="ai-secondary"
                            onClick={handleCopy}
                        >

                            <AdvisorIcon name="copy" />

                            Copy

                        </button>

                    )}

                </div>

                {copyStatus && (

                    <p
                        className="ai-copy-status"
                        role="status"
                    >

                        {copyStatus}

                    </p>

                )}

                {loading ? (

                    <div
                        className="ai-empty"
                        role="status"
                    >

                        <div className="ai-loading-orb">

                            <AdvisorIcon name="sparkles" />

                        </div>

                        <h3>Generating your recommendations</h3>

                        <p>
                            Gemini is preparing suggestions
                            based on your waste statistics.
                        </p>

                        <div className="ai-loading-dots">

                            <span />
                            <span />
                            <span />

                        </div>

                    </div>

                ) : error ? (

                    <div className="ai-error" role="alert">

                        <strong>
                            Unable to generate recommendations
                        </strong>

                        <p>{error}</p>

                        <button
                            className="ai-secondary"
                            disabled={
                                overviewLoading ||
                                !overview ||
                                overview.totalWasteRecords === 0
                            }
                            onClick={handleGenerate}
                        >

                            Try Again

                        </button>

                    </div>

                ) : advice ? (

                    <>

                        <div className="ai-response">

                            {advice}

                        </div>

                        <p className="ai-disclaimer">

                            AI-generated suggestions may not always
                            be accurate or suitable. Review them
                            before implementation.

                        </p>

                    </>

                ) : (

                    <div className="ai-empty">

                        <div className="ai-empty-icon">

                            <AdvisorIcon name="sparkles" />

                        </div>

                        <h3>
                            Your insights will appear here
                        </h3>

                        <p>
                            Generate recommendations to discover
                            practical ways to reduce food waste.
                        </p>

                    </div>

                )}

            </section>

            {/* Privacy notice */}

            <footer className="ai-privacy">

                <AdvisorIcon name="shield" />

                <div>

                    <strong>Privacy-conscious AI</strong>

                    <p>
                        Only aggregated waste statistics are shared
                        with the AI provider. Personal account
                        information is not included.
                    </p>

                </div>

            </footer>

        </main>
    );
}

function StatCard({ icon, label, value, note }) {

    return (

        <article className="ai-stat">

            <div className="ai-icon-box">

                <AdvisorIcon name={icon} />

            </div>

            <span>{label}</span>

            <strong>{value}</strong>

            <small>{note}</small>

        </article>
    );
}

function WorkflowStep({ icon, title, description }) {

    return (

        <div className="ai-workflow-step">

            <div className="ai-workflow-icon">

                <AdvisorIcon name={icon} />

            </div>

            <strong>{title}</strong>

            <span>{description}</span>

        </div>
    );
}

function AdvisorIcon({ name }) {

    const icons = {

        sparkles: (
            <>
                <path d="M12 2l2.5 7.5L22 12l-7.5 2.5L12 22l-2.5-7.5L2 12l7.5-2.5L12 2z" />
                <path d="M5 3v4M3 5h4M19 17v4M17 19h4" />
            </>
        ),

        records: (
            <>
                <rect x="5" y="4" width="14" height="17" rx="2" />
                <rect x="9" y="2" width="6" height="4" rx="1" />
                <path d="M9 11h6M9 15h6M9 18h4" />
            </>
        ),

        food: (
            <>
                <path d="M3 2v7a4 4 0 0 0 8 0V2M7 2v20" />
                <path d="M20 2c-4 3-5 7-5 11h5M20 2v20" />
            </>
        ),

        waste: (
            <>
                <path d="M3 6h18M8 6V3h8v3M5 6l1 15h12l1-15M10 10v7M14 10v7" />
            </>
        ),

        database: (
            <>
                <ellipse cx="12" cy="5" rx="8" ry="3" />
                <path d="M4 5v14c0 4 16 4 16 0V5" />
                <path d="M4 12c0 4 16 4 16 0" />
            </>
        ),

        checklist: (
            <>
                <rect x="4" y="3" width="16" height="18" rx="2" />
                <path d="M7 9l2 2 3-4M14 9h3M7 16l2 2 3-4M14 16h3" />
            </>
        ),

        arrow: (
            <>
                <path d="M4 12h16M14 6l6 6-6 6" />
            </>
        ),

        refresh: (
            <>
                <path d="M20 7a9 9 0 1 0 1 9M20 3v5h-5" />
            </>
        ),

        copy: (
            <>
                <rect x="8" y="8" width="12" height="13" rx="2" />
                <path d="M16 8V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h3" />
            </>
        ),

        shield: (
            <>
                <path d="M12 2l9 4v6c0 5-4 8-9 10-5-2-9-5-9-10V6l9-4z" />
                <path d="M8 12l3 3 5-6" />
            </>
        ),

        info: (
            <>
                <circle cx="12" cy="12" r="9" />
                <path d="M12 11v5M12 7h.01" />
            </>
        )
    };

    return (

        <svg
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.7"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
        >

            {icons[name]}

        </svg>
    );
}