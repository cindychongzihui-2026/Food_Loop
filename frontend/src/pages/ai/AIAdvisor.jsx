import { useState } from "react";
import { generateRecommendations } from "../../services/aiService.js";

export default function AIAdvisor({ token }) {
    const [advice, setAdvice] = useState("");
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);

    async function handleGenerate() {
        setLoading(true);
        setAdvice("");
        setError("");

        try {
            setAdvice(await generateRecommendations(token));
        } catch (error) {
            setError(error.message);
        } finally {
            setLoading(false);
        }
    }

    return (
        <section>
            <h1>AI Waste Advisor</h1>
            {!token && <p>Sign in to generate recommendations.</p>}
            <button onClick={handleGenerate} disabled={!token || loading}>
                {loading ? "Generating…" : "Generate recommendations"}
            </button>
            {error && <p role="alert">{error}</p>}
            {advice && <p style={{ whiteSpace: "pre-wrap", overflowWrap: "anywhere", maxWidth: "65ch", margin: "1rem auto", padding: "0 1rem", textAlign: "left" }}>{advice}</p>}
        </section>
    );
}