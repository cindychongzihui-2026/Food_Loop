import { useEffect, useState } from "react";
import {
    getFoods,
    getFoodById,
    createReservation,
    getFoodImageUrl
} from "../../services/api";

import FoodLoopLogo from "../../assets/foodloop-logo.png";
import "./ExploreFood.css";

const categories = [
    "Rice",
    "Noodles",
    "Bakery",
    "Snacks",
    "Drinks",
    "Others"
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

function Icon({ name, size = 20 }) {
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
            {name === "search" && (
                <>
                    <circle cx="10.5" cy="10.5" r="6.5" />
                    <path d="m16 16 5 5" />
                </>
            )}

            {name === "grid" && (
                <>
                    <rect x="3" y="3" width="7" height="7" rx="1" />
                    <rect x="14" y="3" width="7" height="7" rx="1" />
                    <rect x="3" y="14" width="7" height="7" rx="1" />
                    <rect x="14" y="14" width="7" height="7" rx="1" />
                </>
            )}

            {name === "list" && (
                <>
                    <path d="M8 5h13M8 12h13M8 19h13" />
                    <path d="M3 5h1M3 12h1M3 19h1" />
                </>
            )}

            {name === "location" && (
                <>
                    <path d="M20 10c0 6-8 11-8 11S4 16 4 10a8 8 0 1 1 16 0Z" />
                    <circle cx="12" cy="10" r="2.5" />
                </>
            )}

            {name === "clock" && (
                <>
                    <circle cx="12" cy="12" r="9" />
                    <path d="M12 7v5l3 2" />
                </>
            )}

            {name === "food" && (
                <>
                    <path d="M4 3v7a3 3 0 0 0 6 0V3M7 3v18" />
                    <path d="M18 3c-3 3-4 6-4 10h4v8M18 3v10" />
                </>
            )}

            {name === "filter" && (
                <>
                    <path d="M3 6h18M3 12h18M3 18h18" />
                    <circle cx="8" cy="6" r="2" fill="white" />
                    <circle cx="16" cy="12" r="2" fill="white" />
                    <circle cx="10" cy="18" r="2" fill="white" />
                </>
            )}

            {name === "refresh" && (
                <>
                    <path d="M20 8a9 9 0 1 0 1 7" />
                    <path d="M20 3v5h-5" />
                </>
            )}
        </svg>
    );
}

function ExploreFood({ onNavigate }) {

    const [foods, setFoods] = useState([]);
    const [cafeterias, setCafeterias] = useState([]);

    const [query, setQuery] = useState("");
    const [category, setCategory] = useState("");
    const [cafeteriaId, setCafeteriaId] = useState("");
    const [priceRange, setPriceRange] = useState("");
    const [sort, setSort] = useState("deadlineAsc");
    const [view, setView] = useState("grid");

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");
    const [refresh, setRefresh] = useState(0);

    const [selectedFood, setSelectedFood] = useState(null);
    const [quantity, setQuantity] = useState(1);
    const [reserving, setReserving] = useState(false);
    const [reservationError, setReservationError] = useState("");

    // Load cafeteria options from available listings
    useEffect(() => {
        let cancelled = false;

        async function loadCafeterias() {
            try {
                const result = await getFoods();

                const options = [];

                for (const food of result || []) {
                    const exists = options.some(
                        item => item.id === food.cafeteriaId
                    );

                    if (!exists) {
                        options.push({
                            id: food.cafeteriaId,
                            name: food.cafeteriaName
                                || "Campus Cafeteria"
                        });
                    }
                }

                if (!cancelled) {
                    setCafeterias(options);
                }
            } catch {
                // Food request will display the API error.
            }
        }

        loadCafeterias();

        return () => {
            cancelled = true;
        };
    }, [refresh]);

    // Request filtered and sorted food from Java backend
    useEffect(() => {

        let cancelled = false;

        async function loadFoods() {

            setLoading(true);
            setError("");

            let minPrice = "";
            let maxPrice = "";

            if (priceRange === "free") {
                minPrice = "0";
                maxPrice = "0";
            } else if (priceRange === "below5") {
                maxPrice = "500";
            } else if (priceRange === "5to10") {
                minPrice = "500";
                maxPrice = "1000";
            } else if (priceRange === "above10") {
                minPrice = "1000";
            }

            try {
                const result = await getFoods(
                    query,
                    category,
                    sort,
                    cafeteriaId,
                    minPrice,
                    maxPrice
                );

                if (!cancelled) {
                    setFoods(result || []);
                }

            } catch (err) {

                if (!cancelled) {
                    setError(
                        err.message || "Failed to load food."
                    );
                }

            } finally {

                if (!cancelled) {
                    setLoading(false);
                }
            }
        }

        const timer = setTimeout(loadFoods, 250);

        return () => {
            cancelled = true;
            clearTimeout(timer);
        };

    }, [
        query,
        category,
        cafeteriaId,
        priceRange,
        sort,
        refresh
    ]);

    function clearFilters() {
        setQuery("");
        setCategory("");
        setCafeteriaId("");
        setPriceRange("");
        setSort("deadlineAsc");
    }

    async function openReservation(food) {

        setReservationError("");
        setSuccess("");
        setError("");

        try {

            const latestFood = await getFoodById(
                food.foodId
            );

            setSelectedFood(latestFood);
            setQuantity(1);

        } catch (err) {

            setError(
                err.message || "Food is no longer available."
            );
        }
    }

    function closeReservation() {
        if (!reserving) {
            setSelectedFood(null);
            setReservationError("");
        }
    }

    async function handleReserve(event) {

        event.preventDefault();

        if (!selectedFood || reserving) return;

        setReserving(true);
        setReservationError("");

        try {

            await createReservation(
                selectedFood.foodId,
                Number(quantity)
            );

            setSuccess(
                "Reservation successful! Your food is waiting for you."
            );

            setSelectedFood(null);
            setRefresh(value => value + 1);

        } catch (err) {

            setReservationError(
                err.message || "Failed to reserve food."
            );

            setRefresh(value => value + 1);

        } finally {
            setReserving(false);
        }
    }

    return (
        <main className="ef-page">

            {/* Page Heading */}
            <header className="ef-heading">
                <div>
                    <h1>Explore Food</h1>
                    <p>
                        Discover affordable surplus food around campus.
                    </p>
                </div>

                <button
                    type="button"
                    className="ef-refresh"
                    aria-label="Refresh food listings"
                    onClick={() => setRefresh(value => value + 1)}
                >
                    <Icon name="refresh" />
                </button>
            </header>

            {/* Search Bar */}
            <section className="ef-search">
                <Icon name="search" />

                <input
                    type="search"
                    placeholder="Search food, meals and more..."
                    aria-label="Search food"
                    value={query}
                    onChange={event =>
                        setQuery(event.target.value)
                    }
                />
            </section>

            {/* Filters */}
            <section className="ef-filter-row">

                <div className="ef-filter-label">
                    <Icon name="filter" size={18} />
                    Filters
                </div>

                <select
                    aria-label="Category"
                    value={category}
                    onChange={event =>
                        setCategory(event.target.value)
                    }
                >
                    <option value="">All categories</option>

                    {categories.map(item => (
                        <option key={item} value={item}>
                            {item}
                        </option>
                    ))}
                </select>

                <select
                    aria-label="Cafeteria"
                    value={cafeteriaId}
                    onChange={event =>
                        setCafeteriaId(event.target.value)
                    }
                >
                    <option value="">All cafeterias</option>

                    {cafeterias.map(item => (
                        <option
                            key={item.id}
                            value={item.id}
                        >
                            {item.name}
                        </option>
                    ))}
                </select>

                <select
                    aria-label="Price range"
                    value={priceRange}
                    onChange={event =>
                        setPriceRange(event.target.value)
                    }
                >
                    <option value="">Any price</option>
                    <option value="free">Free food</option>
                    <option value="below5">Up to RM5</option>
                    <option value="5to10">RM5 – RM10</option>
                    <option value="above10">RM10 and above</option>
                </select>

                <button
                    type="button"
                    className="ef-clear"
                    onClick={clearFilters}
                >
                    Clear filters
                </button>
            </section>

            {/* Success message */}
            {success && (
                <div className="ef-success" role="status">
                    <span>{success}</span>

                    <button
                        type="button"
                        onClick={() =>
                            onNavigate("reservations")
                        }
                    >
                        View My Orders →
                    </button>
                </div>
            )}

            {/* Results Toolbar */}
            <section className="ef-toolbar">

                <div className="ef-result-title">
                    <h2>Available Food</h2>

                    <span>
                        {loading ? "Loading..." :
                            `${foods.length} listings`}
                    </span>
                </div>

                <div className="ef-toolbar-actions">

                    <select
                        aria-label="Sort food"
                        value={sort}
                        onChange={event =>
                            setSort(event.target.value)
                        }
                    >
                        <option value="deadlineAsc">
                            Earliest collection
                        </option>
                        <option value="priceAsc">
                            Price: Low to high
                        </option>
                        <option value="priceDesc">
                            Price: High to low
                        </option>
                    </select>

                    <div className="ef-view-toggle">

                        <button
                            type="button"
                            aria-label="Grid view"
                            aria-pressed={view === "grid"}
                            className={view === "grid" ? "active" : ""}
                            onClick={() => setView("grid")}
                        >
                            <Icon name="grid" size={18} />
                        </button>

                        <button
                            type="button"
                            aria-label="List view"
                            aria-pressed={view === "list"}
                            className={view === "list" ? "active" : ""}
                            onClick={() => setView("list")}
                        >
                            <Icon name="list" size={18} />
                        </button>

                    </div>
                </div>
            </section>

            {/* Food Results */}
            {loading ? (

                <div className="ef-empty">
                    Loading available food...
                </div>

            ) : error ? (

                <div className="ef-empty" role="alert">
                    <h3>Unable to load food</h3>
                    <p>{error}</p>

                    <button
                        className="ef-primary"
                        onClick={() =>
                            setRefresh(value => value + 1)
                        }
                    >
                        Try Again
                    </button>
                </div>

            ) : foods.length === 0 ? (

                <div className="ef-empty">

                    <img
                        src={FoodLoopLogo}
                        alt="FoodLoop"
                        className="ef-empty-logo"
                    />

                    <h3>No food available</h3>

                    <p>
                        Try changing your filters or check back
                        for new surplus food listings.
                    </p>

                    <button
                        className="ef-primary"
                        onClick={() => {
                            clearFilters();
                            setRefresh(value => value + 1);
                        }}
                    >
                        Refresh Listings
                    </button>
                </div>

            ) : (

                <section className={`ef-products ${view}`}>

                    {foods.map(food => (

                        <article
                            className="ef-card"
                            key={food.foodId}
                        >

                            <div className="ef-food-image">

                                {food.imageUrl ? (

                                    <img
                                        src={getFoodImageUrl(food.imageUrl)}
                                        alt={food.foodName}
                                        loading="lazy"
                                    />

                                ) : (

                                    <Icon name="food" size={54} />

                                )}

                                {food.discountPercentage > 0 && (
                                    <span className="ef-discount">
                                        -{food.discountPercentage}%
                                    </span>
                                )}

                                <span className="ef-category">
                                    {food.category}
                                </span>
                            </div>

                            <div className="ef-card-content">

                                <h3>{food.foodName}</h3>

                                <div className="ef-location">
                                    <Icon name="location" size={15} />

                                    <span>
                                        {food.cafeteriaName
                                            || "Campus Cafeteria"}
                                    </span>
                                </div>

                                <div className="ef-price">

                                    <strong>
                                        {food.discountedPriceCents === 0
                                            ? "FREE"
                                            : formatMoney(
                                                food.discountedPriceCents
                                            )}
                                    </strong>

                                    {food.originalPriceCents >
                                        food.discountedPriceCents && (
                                            <del>
                                                {formatMoney(
                                                    food.originalPriceCents
                                                )}
                                            </del>
                                        )}
                                </div>

                                <div className="ef-stock">
                                    <span className="ef-stock-dot" />

                                    {food.availableQuantity}
                                    {" "}portions left
                                </div>

                                <div className="ef-deadline">
                                    <Icon name="clock" size={15} />

                                    <span>
                                        Collect by{" "}
                                        {formatDate(
                                            food.collectionDeadline
                                        )}
                                    </span>
                                </div>

                                <button
                                    type="button"
                                    className="ef-primary"
                                    onClick={() =>
                                        openReservation(food)
                                    }
                                >
                                    View & Reserve
                                </button>
                            </div>
                        </article>
                    ))}
                </section>
            )}

            {/* Reservation Modal */}
            {selectedFood && (

                <div className="ef-modal-overlay">

                    <section
                        className="ef-modal"
                        role="dialog"
                        aria-modal="true"
                        aria-labelledby="ef-dialog-title"
                    >

                        <header className="ef-modal-heading">

                            <h2 id="ef-dialog-title">
                                {selectedFood.foodName}
                            </h2>

                            <button
                                type="button"
                                className="ef-close"
                                aria-label="Close reservation"
                                onClick={closeReservation}
                                disabled={reserving}
                            >
                                ×
                            </button>
                        </header>

                        <div className="ef-modal-image">

                            {selectedFood.imageUrl ? (

                                <img
                                    src={getFoodImageUrl(selectedFood.imageUrl)}
                                    alt={selectedFood.foodName}
                                />

                            ) : (

                                <Icon name="food" size={64} />

                            )}

                        </div>

                        <div className="ef-price">
                            <strong>
                                {formatMoney(
                                    selectedFood.discountedPriceCents
                                )}
                            </strong>
                            <span>per portion</span>
                        </div>

                        <p className="ef-description">
                            {selectedFood.description}
                        </p>

                        <div className="ef-details">

                            <p>
                                <strong>Cafeteria</strong>
                                <span>
                                    {selectedFood.cafeteriaName}
                                </span>
                            </p>

                            <p>
                                <strong>Pickup location</strong>
                                <span>
                                    {selectedFood.location
                                        || "Not specified"}
                                </span>
                            </p>

                            <p>
                                <strong>Collection deadline</strong>
                                <span>
                                    {formatDate(
                                        selectedFood.collectionDeadline
                                    )}
                                </span>
                            </p>

                            <p>
                                <strong>Allergens</strong>
                                <span>
                                    {selectedFood.allergens
                                        || "Not specified"}
                                </span>
                            </p>

                            <p>
                                <strong>Dietary information</strong>
                                <span>
                                    {selectedFood.dietaryInfo
                                        || "Not specified"}
                                </span>
                            </p>
                        </div>

                        <form onSubmit={handleReserve}>

                            <label htmlFor="ef-quantity">
                                Quantity
                            </label>

                            <div className="ef-quantity-control">

                                <button
                                    type="button"
                                    disabled={reserving || quantity <= 1}
                                    onClick={() =>
                                        setQuantity(Number(quantity) - 1)
                                    }
                                >
                                    −
                                </button>

                                <input
                                    id="ef-quantity"
                                    type="number"
                                    min="1"
                                    max={selectedFood.availableQuantity}
                                    step="1"
                                    required
                                    disabled={reserving}
                                    value={quantity}
                                    onChange={event =>
                                        setQuantity(event.target.value)
                                    }
                                />

                                <button
                                    type="button"
                                    disabled={
                                        reserving ||
                                        quantity >=
                                        selectedFood.availableQuantity
                                    }
                                    onClick={() =>
                                        setQuantity(Number(quantity) + 1)
                                    }
                                >
                                    +
                                </button>
                            </div>

                            <small>
                                {selectedFood.availableQuantity}
                                {" "}portions available
                            </small>

                            {reservationError && (
                                <p className="ef-error" role="alert">
                                    {reservationError}
                                </p>
                            )}

                            <button
                                type="submit"
                                className="ef-primary"
                                disabled={reserving}
                            >
                                {reserving
                                    ? "Reserving..."
                                    : "Confirm Reservation"}
                            </button>

                            <button
                                type="button"
                                className="ef-secondary"
                                disabled={reserving}
                                onClick={closeReservation}
                            >
                                Cancel
                            </button>
                        </form>
                    </section>
                </div>
            )}
        </main>
    );
}

export default ExploreFood;