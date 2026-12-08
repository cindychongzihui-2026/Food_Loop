import { useState } from "react";
import { recordWaste } from "../../services/impactService.js";
import { ImpactIcon } from "./StudentImpact.jsx";

import "./WastePage.css";

const categories = [
    "Rice",
    "Noodles",
    "Western",
    "Bakery",
    "Snacks",
    "Beverages",
    "Other"
];

function getToday() {
    const now = new Date();

    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, "0");
    const day = String(now.getDate()).padStart(2, "0");

    return `${year}-${month}-${day}`;
}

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
                leftoverQuantity: Number(
                    fields.get("leftoverQuantity")
                ),
                wasteKg: Number(fields.get("wasteKg")),
                reason: fields.get("reason").trim()
            });

            form.reset();

            setMessage(
                "Waste record saved successfully."
            );

        } catch (err) {

            setError(
                err.message || "Unable to save waste record."
            );

        } finally {

            setSaving(false);

        }
    }

    return (
        <main className="wp-page">

            <header className="wp-heading">

                <h1>Record Waste</h1>

                <p>
                    Track daily food waste and improve
                    your sustainability practices.
                </p>

            </header>

            <section className="wp-tip">

                <div className="wp-tip-icon">
                    <ImpactIcon name="leaf" size={30} />
                </div>

                <div>

                    <h3>
                        Small records, meaningful changes.
                    </h3>

                    <p>
                        Accurate waste records help identify
                        opportunities to reduce food waste.
                    </p>

                </div>

            </section>

            <section className="wp-panel">

                <div className="wp-panel-heading">

                    <h2>Waste Details</h2>

                    <p>
                        Enter the details of your cafeteria's
                        food waste.
                    </p>

                </div>

                {!token && (
                    <div className="wp-error" role="alert">
                        Sign in to record waste.
                    </div>
                )}

                {message && (
                    <div className="wp-success" role="status">
                        {message}
                    </div>
                )}

                {error && (
                    <div className="wp-error" role="alert">
                        {error}
                    </div>
                )}

                <form
                    className="wp-form"
                    onSubmit={handleSubmit}
                    onReset={() => {
                        setMessage("");
                        setError("");
                    }}
                >

                    <fieldset disabled={saving || !token}>

                        <div className="wp-form-grid">

                            <label>

                                Date <span>*</span>

                                <input
                                    name="date"
                                    type="date"
                                    defaultValue={getToday()}
                                    max={getToday()}
                                    required
                                />

                            </label>

                            <label>

                                Food Category <span>*</span>

                                <select
                                    name="foodCategory"
                                    defaultValue=""
                                    required
                                >

                                    <option value="" disabled>
                                        Choose a category
                                    </option>

                                    {categories.map(category => (
                                        <option
                                            key={category}
                                            value={category}
                                        >
                                            {category}
                                        </option>
                                    ))}

                                </select>

                            </label>

                            <label>

                                Leftover Portions <span>*</span>

                                <input
                                    name="leftoverQuantity"
                                    type="number"
                                    min="0"
                                    step="1"
                                    placeholder="e.g. 15"
                                    required
                                />

                                <small>
                                    Number of unsold or wasted portions.
                                </small>

                            </label>

                            <label>

                                Waste Weight (kg) <span>*</span>

                                <input
                                    name="wasteKg"
                                    type="number"
                                    min="0"
                                    step="any"
                                    placeholder="e.g. 3.5"
                                    required
                                />

                                <small>
                                    Total estimated or measured weight.
                                </small>

                            </label>

                            <label className="wp-full-width">

                                Reason for Waste <span>*</span>

                                <textarea
                                    name="reason"
                                    rows="5"
                                    placeholder="Describe why the food was wasted..."
                                    required
                                />

                                <small>
                                    Example: Overproduction, low demand,
                                    or expired food.
                                </small>

                            </label>

                        </div>

                        <footer className="wp-form-actions">

                            <button
                                type="reset"
                                className="wp-secondary"
                            >
                                Clear Form
                            </button>

                            <button
                                type="submit"
                                className="wp-primary"
                            >
                                {saving
                                    ? "Saving..."
                                    : "Save Waste Record"}
                            </button>

                        </footer>

                    </fieldset>

                </form>

            </section>

            <p className="wp-footnote">
                Recorded waste is tracked separately from
                food rescued through FoodLoop reservations.
            </p>

        </main>
    );
}