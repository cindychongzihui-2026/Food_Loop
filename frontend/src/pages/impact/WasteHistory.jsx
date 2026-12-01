import { useEffect, useState } from "react";
import { getWasteRecords } from "../../services/impactService.js";

export default function WasteHistory({ token }) {
    if (!token) return <p>Sign in to view waste history.</p>;

    return <WasteHistoryList key={token} token={token} />;
}

function WasteHistoryList({ token }) {
    const [records, setRecords] = useState(null);
    const [error, setError] = useState("");

    useEffect(() => {
        let cancelled = false;

        getWasteRecords(token)
            .then((data) => {
                if (!cancelled) setRecords(data);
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
            <h1>Waste Record History</h1>

            {error && <p role="alert">{error}</p>}
            {!error && records === null && <p>Loading waste records…</p>}
            {records?.length === 0 && <p>No waste records yet.</p>}

            {records?.length > 0 && (
                <table>
                    <thead>
                        <tr>
                            <th scope="col">Date</th>
                            <th scope="col">Category</th>
                            <th scope="col">Portions</th>
                            <th scope="col">Weight (kg)</th>
                            <th scope="col">Reason</th>
                        </tr>
                    </thead>
                    <tbody>
                        {records.map((record) => (
                            <tr key={record.recordId}>
                                <td>{record.date}</td>
                                <td>{record.foodCategory}</td>
                                <td>{record.leftoverQuantity}</td>
                                <td>{record.wasteKg}</td>
                                <td>{record.reason}</td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            )}
        </section>
    );
}