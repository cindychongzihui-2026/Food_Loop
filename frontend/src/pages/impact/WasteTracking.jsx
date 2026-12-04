import { useState } from "react";
import { recordWaste } from "../../services/impactService.js";
import "./Impact.css";
const categories = ["Rice", "Noodles", "Bakery", "Snacks", "Beverages", "Other"];

export default function WasteTracking({ token }) {
    const [saving, setSaving] = useState(false);
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");

    async function handleSubmit(event) {
        event.preventDefault();
        if (!token || saving) return;

        const form = event.currentTarget;
        const fields = new FormData(form);

        setSaving(true);
        setMessage("");
        setError("");

        try {
            await recordWaste(token, {
                date: fields.get("date"),
                foodCategory: fields.get("foodCategory"),
                leftoverQuantity: Number(fields.get("leftoverQuantity")),
                wasteKg: Number(fields.get("wasteKg")),
                reason: fields.get("reason").trim(),
            });
            form.reset();
            setMessage("Waste record saved.");
        } catch (error) {
            setError(error.message);
        } finally {
            setSaving(false);
        }
    }

    return (
        <section>
            <h1>Record Daily Food Waste</h1>
            {!token && <p>Sign in to record waste.</p>}

            <form className="waste-form" onSubmit={handleSubmit}>
                <label>
                    Date
                    <input name="date" type="date" required />
                </label>

                <label>
                    Food category
                    <select name="foodCategory" defaultValue="" required>
                        <option value="" disabled>Choose a category</option>
                        {categories.map((category) => (
                            <option key={category} value={category}>{category}</option>
                        ))}
                    </select>
                </label>

                <label>
                    Leftover portions
                    <input name="leftoverQuantity" type="number" min="0" step="1" required />
                </label>

                <label>
                    Waste weight (kg)
                    <input name="wasteKg" type="number" min="0" step="any" required />
                </label>

                <label>
                    Reason
                    <textarea name="reason" required />
                </label>

                <button type="submit" disabled={!token || saving}>
                    {saving ? "Saving…" : "Save waste record"}
                </button>
            </form>

            {message && <p role="status">{message}</p>}
            {error && <p role="alert">{error}</p>}
        </section>
    );
}