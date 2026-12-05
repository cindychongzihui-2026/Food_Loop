import { useState } from "react";
import { generateReport } from "../../services/impactService.js";

export default function SustainabilityReport({ token }) {
    if (!token) return <p>Sign in to generate a report.</p>;

    return <ReportPanel key={token} token={token} />;
}

function ReportPanel({ token }) {
    const [report, setReport] = useState("");
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);

    async function handleGenerate() {
        setLoading(true);
        setReport("");
        setError("");

        try {
            setReport(await generateReport(token));
        } catch (error) {
            setError(error.message);
        } finally {
            setLoading(false);
        }
    }

    function handleDownload() {
        const file = new Blob([report], { type: "text/plain;charset=utf-8" });
        const url = URL.createObjectURL(file);
        const link = document.createElement("a");
        link.href = url;
        link.download = "FoodLoop_Sustainability_Report.txt";
        link.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
    }

    return (
        <section>
            <h1>Sustainability Report</h1>
            <button type="button" onClick={handleGenerate} disabled={loading}>
                {loading ? "Generating…" : "Generate report"}
            </button>
            {error && <p role="alert">{error}</p>}
            {report && (
                <>
                    <pre style={{ whiteSpace: "pre-wrap" }}>{report}</pre>
                    <button type="button" onClick={handleDownload}>
                        Download as text
                    </button>
                </>
            )}
        </section>
    );
}