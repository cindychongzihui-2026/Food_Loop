import { useEffect, useState } from "react";
import { getImpactSummary } from "../../services/impactService.js";

const ringgit = new Intl.NumberFormat("en-MY", {
    style: "currency",
    currency: "MYR",
});

export default function StudentImpact({ token, showWaste = false }) {
    if (!token) return <p>Sign in to view your impact.</p>;

    return <StudentImpactSummary key={token} token={token} showWaste={showWaste} />;
}

function StudentImpactSummary({ token, showWaste }) {
    const [summary, setSummary] = useState(null);
    const [error, setError] = useState("");

    useEffect(() => {
        let cancelled = false;

        getImpactSummary(token)
            .then((data) => {
                if (!cancelled) setSummary(data);
            })
            .catch((error) => {
                if (!cancelled) setError(error.message);
            });

        return () => {
            cancelled = true;
        };
    }, [token]);

    return (
        <section>
            <h1>Your Sustainability Impact</h1>

            {error && <p role="alert">{error}</p>}
            {!error && !summary && <p>Loading your impact…</p>}

            {summary && (
                <dl>
                    <dt>Meals rescued</dt>
                    <dd>{summary.mealsRescued}</dd>
                    <dt>Money saved</dt>
                    <dd>{ringgit.format(summary.moneySavedCents / 100)}</dd>
                                    {showWaste && (
                        <>
                            <dt>Recorded food waste</dt>
                            <dd>
                                {Number.isFinite(summary.recordedWasteKg)
                                    ? `${summary.recordedWasteKg} kg`
                                    : "Unavailable"}
                            </dd>
                        </>
                    )}
                </dl>
            )}
        </section>
    );
}