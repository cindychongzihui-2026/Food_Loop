import { useState } from "react";
import {
  getFoods,
  getFoodById,
  createReservation,
} from "../../services/api";

function formatPrice(cents) {
  return `RM ${(Number(cents) / 100).toFixed(2)}`;
}

function formatDate(date) {
  if (!date) return "Not available";

  return new Date(date).toLocaleString();
}

function StudentFoodPage() {
  const [foods, setFoods] = useState([]);
  const [selectedFood, setSelectedFood] = useState(null);

  const [search, setSearch] = useState("");
  const [category, setCategory] = useState("");
  const [sort, setSort] = useState("deadlineAsc");

  const [quantity, setQuantity] = useState(1);

  const [loading, setLoading] = useState(false);
  const [detailsLoading, setDetailsLoading] = useState(false);
  const [reserving, setReserving] = useState(false);

  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function loadFoods(filters = {}) {
    try {
      setLoading(true);
      setError("");
      setMessage("");

      const result = await getFoods({
        query: filters.query ?? search,
        category: filters.category ?? category,
        sort: filters.sort ?? sort,
      });

      setFoods(Array.isArray(result) ? result : []);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  async function openFoodDetails(foodId) {
    try {
      setDetailsLoading(true);
      setError("");
      setSelectedFood(null);
      setQuantity(1);

      const food = await getFoodById(foodId);
      setSelectedFood(food);
    } catch (err) {
      setError(err.message);
    } finally {
      setDetailsLoading(false);
    }
  }

  async function handleReservation() {
    if (!selectedFood) return;

    if (
      quantity < 1 ||
      quantity > selectedFood.availableQuantity
    ) {
      setError("Please select a valid reservation quantity.");
      return;
    }

    try {
      setReserving(true);
      setError("");
      setMessage("");

      await createReservation(selectedFood.foodId, quantity);

      setMessage("Reservation created successfully!");
      setSelectedFood(null);

      await loadFoods();
    } catch (err) {
      setError(err.message);
    } finally {
      setReserving(false);
    }
  }

  const categories = [
    ...new Set(
      foods.map((food) => food.category).filter(Boolean)
    ),
  ];

  return (
    <div className="student-food-page">
      <header>
        <h1>Available Food</h1>
        <p>
          Discover surplus food and reserve your favourites.
        </p>
      </header>

      <section className="food-filters">
        <input
          type="text"
          placeholder="Search food..."
          value={search}
          onChange={(event) => setSearch(event.target.value)}
        />

        <select
          value={category}
          onChange={(event) => setCategory(event.target.value)}
        >
          <option value="">All Categories</option>

          {categories.map((item) => (
            <option key={item} value={item}>
              {item}
            </option>
          ))}
        </select>

        <select
          value={sort}
          onChange={(event) => setSort(event.target.value)}
        >
          <option value="deadlineAsc">
            Nearest Collection Deadline
          </option>
          <option value="priceAsc">Lowest Price</option>
          <option value="priceDesc">Highest Price</option>
        </select>

        <button
          onClick={() =>
            loadFoods({ query: search, category, sort })
          }
          disabled={loading}
        >
          {loading ? "Loading..." : "Apply Filters"}
        </button>

        <button
          onClick={() => loadFoods()}
          disabled={loading}
        >
          Refresh
        </button>
      </section>

      {message && (
        <p className="success-message">{message}</p>
      )}

      {error && (
        <p className="error-message">{error}</p>
      )}

      {loading ? (
        <p>Loading available food...</p>
      ) : foods.length === 0 ? (
        <p>No available food listings found.</p>
      ) : (
        <section className="food-list">
          {foods.map((food) => (
            <article
              className="food-card"
              key={food.foodId}
            >
              <h2>{food.foodName}</h2>

              <p>{food.description}</p>

              <p>Category: {food.category}</p>

              <p>
                Cafeteria:{" "}
                {food.cafeteriaName || "Not available"}
              </p>

              <p>
                Location:{" "}
                {food.location || "Not available"}
              </p>

              <p>
                Original Price:{" "}
                <s>
                  {formatPrice(food.originalPriceCents)}
                </s>
              </p>

              <p>
                Discounted Price:{" "}
                <strong>
                  {formatPrice(food.discountedPriceCents)}
                </strong>
              </p>

              <p>
                Available Quantity: {food.availableQuantity}
              </p>

              <p>
                Collection Deadline:{" "}
                {formatDate(food.collectionDeadline)}
              </p>

              <button
                onClick={() => openFoodDetails(food.foodId)}
                disabled={detailsLoading}
              >
                View Details
              </button>
            </article>
          ))}
        </section>
      )}

      {detailsLoading && (
        <p>Loading food details...</p>
      )}

      {selectedFood && (
        <section className="food-details">
          <h2>{selectedFood.foodName}</h2>

          <p>{selectedFood.description}</p>

          <p>Category: {selectedFood.category}</p>

          <p>
            Cafeteria:{" "}
            {selectedFood.cafeteriaName || "Not available"}
          </p>

          <p>
            Location:{" "}
            {selectedFood.location || "Not available"}
          </p>

          <p>
            Original Price:{" "}
            {formatPrice(selectedFood.originalPriceCents)}
          </p>

          <p>
            Discounted Price:{" "}
            {formatPrice(selectedFood.discountedPriceCents)}
          </p>

          <p>
            Available Quantity:{" "}
            {selectedFood.availableQuantity}
          </p>

          <p>
            Prepared At:{" "}
            {formatDate(selectedFood.preparedAt)}
          </p>

          <p>
            Collection Deadline:{" "}
            {formatDate(selectedFood.collectionDeadline)}
          </p>

          <p>
            Allergens:{" "}
            {selectedFood.allergens || "Not specified"}
          </p>

          <p>
            Dietary Information:{" "}
            {selectedFood.dietaryInfo || "Not specified"}
          </p>

          <label>
            Reservation Quantity:

            <input
              type="number"
              min="1"
              max={selectedFood.availableQuantity}
              value={quantity}
              onChange={(event) =>
                setQuantity(Number(event.target.value))
              }
            />
          </label>

          <button
            onClick={handleReservation}
            disabled={
              reserving ||
              selectedFood.availableQuantity < 1
            }
          >
            {reserving ? "Reserving..." : "Reserve Food"}
          </button>

          <button
            onClick={() => setSelectedFood(null)}
            disabled={reserving}
          >
            Close
          </button>
        </section>
      )}
    </div>
  );
}

export default StudentFoodPage;
