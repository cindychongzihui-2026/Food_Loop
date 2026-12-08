import { useEffect, useState } from "react";

import {
    getCafeteriaFoodOverview,
    createFood,
    updateFood,
    deactivateFood,
    uploadFoodImage,
    getFoodImageUrl
} from "../../services/api";

import FoodLoopLogo from "../../assets/foodloop-logo.png";

import "./FoodManagement.css";

const categories = [
    "Rice",
    "Noodles",
    "Western",
    "Bakery",
    "Snacks",
    "Beverages",
    "Others"
];

const statusOptions = [
    { value: "", label: "All listings" },
    { value: "ACTIVE", label: "Active" },
    { value: "SOLD_OUT", label: "Sold out" },
    { value: "EXPIRED", label: "Expired" },
    { value: "INACTIVE", label: "Inactive" }
];

function formatMoney(cents) {
    return new Intl.NumberFormat("en-MY", {
        style: "currency",
        currency: "MYR"
    }).format(cents / 100);
}

function formatDate(value) {
    return new Date(value).toLocaleString("en-MY", {
        day: "numeric",
        month: "short",
        hour: "numeric",
        minute: "2-digit"
    });
}

function localDateTime(date) {
    const pad = value =>
        String(value).padStart(2, "0");

    return (
        date.getFullYear() + "-" +
        pad(date.getMonth() + 1) + "-" +
        pad(date.getDate()) + "T" +
        pad(date.getHours()) + ":" +
        pad(date.getMinutes())
    );
}

function emptyForm() {
    return {
        foodName: "",
        description: "",
        category: "Rice",
        originalPriceCents: "",
        discountedPriceCents: "",
        initialQuantity: "",
        preparedAt: localDateTime(new Date()),
        collectionDeadline: "",
        allergens: "",
        dietaryInfo: ""
    };
}

function FoodManagement() {

    const [overview, setOverview] = useState(null);

    const [query, setQuery] = useState("");
    const [status, setStatus] = useState("");
    const [refresh, setRefresh] = useState(0);

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    const [modal, setModal] = useState(null);
    const [selectedFood, setSelectedFood] = useState(null);

    const [form, setForm] = useState(emptyForm);

    const [saving, setSaving] = useState(false);
    const [formError, setFormError] = useState("");
    const [imageFile, setImageFile] = useState(null);
    const [imagePreview, setImagePreview] = useState("");

    const foods = overview?.foods || [];

    useEffect(() => {

        if (!imageFile) return;

        const previewUrl = URL.createObjectURL(imageFile);

        setImagePreview(previewUrl);

        return () => {
            URL.revokeObjectURL(previewUrl);
        };

    }, [imageFile]);

    useEffect(() => {

        let cancelled = false;

        async function loadOverview() {

            setLoading(true);
            setError("");

            try {

                const result = await getCafeteriaFoodOverview(
                    query,
                    status
                );

                if (!cancelled) {
                    setOverview(result);
                }

            } catch (err) {

                if (!cancelled) {
                    setError(
                        err.message || "Failed to load food listings."
                    );
                }

            } finally {

                if (!cancelled) {
                    setLoading(false);
                }
            }
        }

        const timer = setTimeout(loadOverview, 250);

        return () => {
            cancelled = true;
            clearTimeout(timer);
        };

    }, [query, status, refresh]);

    function changeField(event) {

        const { name, value } = event.target;

        setForm(previous => ({
            ...previous,
            [name]: value
        }));
    }

    function handleImageChange(event) {

        const file = event.target.files?.[0];

        if (!file) return;

        const allowedTypes = [
            "image/jpeg",
            "image/png",
            "image/webp"
        ];

        if (!allowedTypes.includes(file.type)) {

            setFormError(
                "Only JPG, PNG and WEBP images are supported."
            );

            event.target.value = "";
            return;
        }

        if (file.size > 5 * 1024 * 1024) {

            setFormError(
                "Image size cannot exceed 5 MB."
            );

            event.target.value = "";
            return;
        }

        setFormError("");
        setImageFile(file);
    }

    function openAdd() {

        setForm(emptyForm());
        setSelectedFood(null);

        setImageFile(null);
        setImagePreview("");

        setFormError("");
        setSuccess("");
        setModal("add");
    }

    function openEdit(food) {

        setImageFile(null);

        setImagePreview(
            getFoodImageUrl(food.imageUrl) || ""
        );

        setSelectedFood(food);

        setForm({
            foodName: food.foodName,
            description: food.description,
            category: food.category,
            originalPriceCents:
                food.originalPriceCents / 100,
            discountedPriceCents:
                food.discountedPriceCents / 100,
            initialQuantity: food.initialQuantity,
            preparedAt: food.preparedAt.slice(0, 16),
            collectionDeadline:
                food.collectionDeadline.slice(0, 16),
            allergens: food.allergens || "",
            dietaryInfo: food.dietaryInfo || ""
        });

        setFormError("");
        setSuccess("");
        setModal("edit");
    }

    function openDeactivate(food) {

        setSelectedFood(food);
        setFormError("");
        setSuccess("");
        setModal("deactivate");
    }

    function closeModal() {

        if (!saving) {

            setModal(null);
            setSelectedFood(null);
            setFormError("");
        }
    }

    async function handleSubmit(event) {

        event.preventDefault();

        if (saving) return;

        setSaving(true);
        setFormError("");

        const payload = {
            foodName: form.foodName.trim(),
            description: form.description.trim(),
            category: form.category,

            originalPriceCents: Math.round(
                Number(form.originalPriceCents) * 100
            ),

            discountedPriceCents: Math.round(
                Number(form.discountedPriceCents) * 100
            ),

            allergens: form.allergens.trim(),
            dietaryInfo: form.dietaryInfo.trim()
        };

        try {

            let savedFood;

            if (modal === "add") {

                payload.initialQuantity =
                    Number(form.initialQuantity);

                payload.preparedAt =
                    form.preparedAt;

                payload.collectionDeadline =
                    form.collectionDeadline;

                savedFood = await createFood(payload);

            } else {

                savedFood = await updateFood(
                    selectedFood.foodId,
                    payload
                );
            }

            // Upload image after food listing is saved
            if (imageFile) {

                try {

                    await uploadFoodImage(
                        savedFood.foodId,
                        imageFile
                    );

                } catch (imageError) {

                    setSuccess(
                        "Food listing saved, but image upload failed. " +
                        "Please edit the listing to upload again. " +
                        imageError.message
                    );

                    setImageFile(null);
                    setImagePreview("");
                    setModal(null);
                    setRefresh(value => value + 1);

                    return;
                }
            }

            setSuccess(
                modal === "add"
                    ? "Food listing published successfully."
                    : "Food listing updated successfully."
            );

            setImageFile(null);
            setImagePreview("");
            setModal(null);

            setRefresh(value => value + 1);

        } catch (err) {

            setFormError(
                err.message || "Failed to save food."
            );

        } finally {

            setSaving(false);
        }
    }

    async function handleDeactivate() {

        if (!selectedFood || saving) return;

        setSaving(true);
        setFormError("");

        try {

            await deactivateFood(selectedFood.foodId);

            setSuccess("Food listing deactivated successfully.");

            setModal(null);
            setRefresh(value => value + 1);

        } catch (err) {

            setFormError(
                err.message || "Failed to deactivate food."
            );

        } finally {
            setSaving(false);
        }
    }

    return (
        <main className="fm-page">

            {/* Page header */}
            <header className="fm-heading">

                <div>
                    <h1>Food Management</h1>

                    <p>
                        Manage your surplus food listings
                        and monitor available stock.
                    </p>
                </div>

                <button
                    type="button"
                    className="fm-primary"
                    onClick={openAdd}
                >
                    <span className="fm-plus">+</span>
                    Add Food
                </button>
            </header>

            {/* Statistics */}
            <section className="fm-stats">

                {[
                    ["Total Listings", overview?.totalListings],
                    ["Active Listings", overview?.activeListings],
                    ["Available Portions", overview?.availablePortions],
                    ["Sold Out", overview?.soldOutListings]
                ].map(([label, value]) => (

                    <article
                        className="fm-stat-card"
                        key={label}
                    >
                        <span>{label}</span>
                        <strong>{value ?? "—"}</strong>
                    </article>
                ))}
            </section>

            {success && (
                <div className="fm-success" role="status">
                    {success}
                </div>
            )}

            {/* Search */}
            <div className="fm-search">

                <svg
                    width="20"
                    height="20"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="1.7"
                    aria-hidden="true"
                >
                    <circle cx="10.5" cy="10.5" r="6.5" />
                    <path d="m16 16 5 5" />
                </svg>

                <input
                    type="search"
                    placeholder="Search food listings..."
                    aria-label="Search food listings"
                    value={query}
                    onChange={event =>
                        setQuery(event.target.value)
                    }
                />
            </div>

            {/* Status filters */}
            <section className="fm-filters">

                {statusOptions.map(item => (

                    <button
                        type="button"
                        key={item.value}
                        className={
                            status === item.value
                                ? "active" : ""
                        }
                        onClick={() =>
                            setStatus(item.value)
                        }
                    >
                        {item.label}
                    </button>
                ))}

                <button
                    type="button"
                    className="fm-refresh"
                    onClick={() =>
                        setRefresh(value => value + 1)
                    }
                >
                    Refresh
                </button>

            </section>

            {/* Table */}
            <section className="fm-table-panel">

                <header className="fm-table-header">

                    <h2>Food Listings</h2>

                    <span>
                        {loading
                            ? "Loading..."
                            : `${foods.length} listings`}
                    </span>

                </header>

                {loading ? (

                    <div className="fm-empty">
                        Loading food listings...
                    </div>

                ) : error ? (

                    <div className="fm-empty" role="alert">

                        <h3>Unable to load listings</h3>

                        <p>{error}</p>

                        <button
                            className="fm-primary"
                            onClick={() =>
                                setRefresh(value => value + 1)
                            }
                        >
                            Try Again
                        </button>

                    </div>

                ) : foods.length === 0 ? (

                    <div className="fm-empty">

                        <img src={FoodLoopLogo} alt="FoodLoop" />

                        <h3>No food listings found</h3>

                        <p>
                            Add surplus food or change your filters.
                        </p>

                        <button
                            className="fm-primary"
                            onClick={openAdd}
                        >
                            + Add Food
                        </button>

                    </div>

                ) : (

                    <div className="fm-table-scroll">

                        <table className="fm-table">

                            <thead>
                                <tr>
                                    <th>Food Name</th>
                                    <th>Category</th>
                                    <th>Price</th>
                                    <th>Stock</th>
                                    <th>Collection Deadline</th>
                                    <th>Status</th>
                                    <th>Actions</th>
                                </tr>
                            </thead>

                            <tbody>

                                {foods.map(food => (

                                    <tr key={food.foodId}>

                                        <td>
                                            <div className="fm-food-name">

                                                <div className="fm-thumbnail">

                                                    {food.imageUrl ? (

                                                        <img
                                                            src={getFoodImageUrl(food.imageUrl)}
                                                            alt={food.foodName}
                                                            loading="lazy"
                                                        />

                                                    ) : (

                                                        <svg
                                                            width="21"
                                                            height="21"
                                                            viewBox="0 0 24 24"
                                                            fill="none"
                                                            stroke="currentColor"
                                                            strokeWidth="1.6"
                                                            aria-hidden="true"
                                                        >
                                                            <path d="M4 3v7a3 3 0 0 0 6 0V3M7 3v18" />
                                                            <path d="M18 3c-3 3-4 6-4 10h4v8M18 3v10" />
                                                        </svg>

                                                    )}

                                                </div>

                                                <div>
                                                    <strong>
                                                        {food.foodName}
                                                    </strong>

                                                    <small>
                                                        {food.foodId.slice(0, 8)}
                                                    </small>
                                                </div>

                                            </div>
                                        </td>

                                        <td>{food.category}</td>

                                        <td>
                                            <div className="fm-price">

                                                <strong>
                                                    {formatMoney(
                                                        food.discountedPriceCents
                                                    )}
                                                </strong>

                                                <del>
                                                    {formatMoney(
                                                        food.originalPriceCents
                                                    )}
                                                </del>

                                            </div>
                                        </td>

                                        <td>
                                            <strong>
                                                {food.availableQuantity}
                                            </strong>

                                            {" / "}
                                            {food.initialQuantity}
                                        </td>

                                        <td>
                                            {formatDate(
                                                food.collectionDeadline
                                            )}
                                        </td>

                                        <td>
                                            <span className={
                                                `fm-status ${food.status?.toLowerCase()}`
                                            }>
                                                {food.status?.replace("_", " ")}
                                            </span>
                                        </td>

                                        <td>
                                            <div className="fm-actions">

                                                <button
                                                    type="button"
                                                    disabled={!food.active}
                                                    onClick={() =>
                                                        openEdit(food)
                                                    }
                                                >
                                                    Edit
                                                </button>

                                                <button
                                                    type="button"
                                                    className="fm-danger-text"
                                                    disabled={!food.active}
                                                    onClick={() =>
                                                        openDeactivate(food)
                                                    }
                                                >
                                                    Deactivate
                                                </button>
                                            </div>
                                        </td>

                                    </tr>
                                ))}

                            </tbody>
                        </table>
                    </div>
                )}
            </section>

            {/* Add / Edit Modal */}
            {(modal === "add" || modal === "edit") && (

                <div className="fm-overlay">

                    <section
                        className="fm-modal"
                        role="dialog"
                        aria-modal="true"
                        aria-labelledby="fm-modal-title"
                    >

                        <header className="fm-modal-heading">

                            <div>
                                <h2 id="fm-modal-title">
                                    {modal === "add"
                                        ? "Add New Food"
                                        : "Edit Food Listing"}
                                </h2>

                                <p>
                                    Enter your surplus food information.
                                </p>
                            </div>

                            <button
                                type="button"
                                aria-label="Close form"
                                className="fm-close"
                                disabled={saving}
                                onClick={closeModal}
                            >
                                ×
                            </button>
                        </header>

                        <form onSubmit={handleSubmit}>

                            <div className="fm-form-grid">

                                <div className="fm-image-field">

                                    <label className="fm-image-label">
                                        Food Image
                                    </label>

                                    <label className="fm-image-upload">

                                        {imagePreview ? (

                                            <img
                                                src={imagePreview}
                                                alt="Food image preview"
                                            />

                                        ) : (

                                            <div className="fm-image-placeholder">

                                                <svg
                                                    width="36"
                                                    height="36"
                                                    viewBox="0 0 24 24"
                                                    fill="none"
                                                    stroke="currentColor"
                                                    strokeWidth="1.5"
                                                    aria-hidden="true"
                                                >
                                                    <rect
                                                        x="3"
                                                        y="3"
                                                        width="18"
                                                        height="18"
                                                        rx="3"
                                                    />

                                                    <circle
                                                        cx="8.5"
                                                        cy="8.5"
                                                        r="1.5"
                                                    />

                                                    <path d="m3 17 5-5 4 4 4-5 5 6" />
                                                </svg>

                                                <strong>Click to upload food image</strong>

                                                <small>
                                                    JPG, PNG or WEBP · Maximum 5 MB
                                                </small>

                                            </div>
                                        )}

                                        <input
                                            type="file"
                                            accept="image/jpeg,image/png,image/webp"
                                            onChange={handleImageChange}
                                            disabled={saving}
                                            aria-label="Upload food image"
                                        />

                                    </label>

                                    {imagePreview && (
                                        <small className="fm-image-hint">
                                            Click the image to choose another photo.
                                        </small>
                                    )}

                                </div>

                                <label className="fm-field full">
                                    Food Name

                                    <input
                                        name="foodName"
                                        value={form.foodName}
                                        onChange={changeField}
                                        required
                                    />
                                </label>

                                <label className="fm-field full">
                                    Description

                                    <textarea
                                        name="description"
                                        value={form.description}
                                        onChange={changeField}
                                        rows="3"
                                        required
                                    />
                                </label>

                                <label className="fm-field">
                                    Category

                                    <select
                                        name="category"
                                        value={form.category}
                                        onChange={changeField}
                                    >
                                        {categories.map(category => (
                                            <option key={category}>
                                                {category}
                                            </option>
                                        ))}
                                    </select>
                                </label>

                                <label className="fm-field">
                                    Initial Quantity

                                    <input
                                        type="number"
                                        name="initialQuantity"
                                        min="1"
                                        step="1"
                                        value={form.initialQuantity}
                                        onChange={changeField}
                                        disabled={modal === "edit"}
                                        required
                                    />
                                </label>

                                <label className="fm-field">
                                    Original Price (RM)

                                    <input
                                        type="number"
                                        name="originalPriceCents"
                                        min="0"
                                        step="0.01"
                                        value={form.originalPriceCents}
                                        onChange={changeField}
                                        required
                                    />
                                </label>

                                <label className="fm-field">
                                    Discounted Price (RM)

                                    <input
                                        type="number"
                                        name="discountedPriceCents"
                                        min="0"
                                        step="0.01"
                                        value={form.discountedPriceCents}
                                        onChange={changeField}
                                        required
                                    />
                                </label>

                                <label className="fm-field">
                                    Preparation Time

                                    <input
                                        type="datetime-local"
                                        name="preparedAt"
                                        value={form.preparedAt}
                                        onChange={changeField}
                                        disabled={modal === "edit"}
                                        required
                                    />
                                </label>

                                <label className="fm-field">
                                    Collection Deadline

                                    <input
                                        type="datetime-local"
                                        name="collectionDeadline"
                                        value={form.collectionDeadline}
                                        onChange={changeField}
                                        disabled={modal === "edit"}
                                        required
                                    />
                                </label>

                                <label className="fm-field full">
                                    Allergens

                                    <input
                                        name="allergens"
                                        placeholder="e.g. Soy, peanuts, milk"
                                        value={form.allergens}
                                        onChange={changeField}
                                    />
                                </label>

                                <label className="fm-field full">
                                    Dietary Information

                                    <input
                                        name="dietaryInfo"
                                        placeholder="e.g. Vegetarian"
                                        value={form.dietaryInfo}
                                        onChange={changeField}
                                    />
                                </label>

                            </div>

                            {formError && (
                                <p className="fm-error" role="alert">
                                    {formError}
                                </p>
                            )}

                            <footer className="fm-modal-actions">

                                <button
                                    type="button"
                                    className="fm-secondary"
                                    disabled={saving}
                                    onClick={closeModal}
                                >
                                    Cancel
                                </button>

                                <button
                                    type="submit"
                                    className="fm-primary"
                                    disabled={saving}
                                >
                                    {saving
                                        ? "Saving..."
                                        : modal === "add"
                                            ? "Publish Food"
                                            : "Save Changes"}
                                </button>

                            </footer>

                        </form>
                    </section>
                </div>
            )}

            {/* Deactivation Confirmation */}
            {modal === "deactivate" && selectedFood && (

                <div className="fm-overlay">

                    <section
                        className="fm-modal fm-confirm"
                        role="dialog"
                        aria-modal="true"
                        aria-labelledby="fm-confirm-title"
                    >

                        <h2 id="fm-confirm-title">
                            Deactivate Food?
                        </h2>

                        <p>
                            Are you sure you want to deactivate
                            {" "}<strong>{selectedFood.foodName}</strong>?
                        </p>

                        <p>
                            This listing will no longer appear in
                            Explore Food. Historical records will
                            be retained.
                        </p>

                        {formError && (
                            <p className="fm-error" role="alert">
                                {formError}
                            </p>
                        )}

                        <footer className="fm-modal-actions">

                            <button
                                className="fm-secondary"
                                onClick={closeModal}
                                disabled={saving}
                            >
                                Cancel
                            </button>

                            <button
                                className="fm-danger"
                                disabled={saving}
                                onClick={handleDeactivate}
                            >
                                {saving
                                    ? "Deactivating..."
                                    : "Deactivate"}
                            </button>

                        </footer>
                    </section>
                </div>
            )}
        </main>
    );
}

export default FoodManagement;