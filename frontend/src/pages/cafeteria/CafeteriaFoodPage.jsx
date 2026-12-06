import { useState } from "react";
import {
  getCafeteriaFoods,
  createFood,
  updateFood,
  deactivateFood,
} from "../../services/api";

function formatPrice(cents) {
  return `RM ${(Number(cents) / 100).toFixed(2)}`;
}

function formatDate(date) {
  if (!date) return "Not available";

  return new Date(date).toLocaleString();
}

function getStatus(food) {
  if (!food.active) return "Inactive";

  if (food.availableQuantity <= 0) {
    return "Out of Stock";
  }

  if (
    food.collectionDeadline &&
    new Date(food.collectionDeadline) < new Date()
  ) {
    return "Expired";
  }

  return "Active";
}

function toDateTimeInput(date) {
  if (!date) return "";

  return String(date).slice(0, 16);
}

function CafeteriaFoodPage() {
  const [foods, setFoods] = useState([]);

  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);

  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const [editingFood, setEditingFood] = useState(null);
  const [showForm, setShowForm] = useState(false);

  const emptyForm = {
    foodName: "",
    description: "",
    category: "",
    originalPrice: "",
    discountedPrice: "",
    initialQuantity: "",
    preparedAt: "",
    collectionDeadline: "",
    allergens: "",
    dietaryInfo: "",
  };

  const [form, setForm] = useState(emptyForm);

  async function loadFoods() {
    try {
      setLoading(true);
      setError("");

      const result = await getCafeteriaFoods();

      setFoods(Array.isArray(result) ? result : []);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  function handleChange(event) {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]: value,
    }));
  }

  function openAddForm() {
    setEditingFood(null);
    setForm(emptyForm);
    setShowForm(true);
    setError("");
    setMessage("");
  }

  function openEditForm(food) {
    setEditingFood(food);

    setForm({
      foodName: food.foodName || "",
      description: food.description || "",
      category: food.category || "",
      originalPrice: (
        Number(food.originalPriceCents) / 100
      ).toFixed(2),
      discountedPrice: (
        Number(food.discountedPriceCents) / 100
      ).toFixed(2),
      initialQuantity: "",
      preparedAt: toDateTimeInput(food.preparedAt),
      collectionDeadline: toDateTimeInput(
        food.collectionDeadline
      ),
      allergens: food.allergens || "",
      dietaryInfo: food.dietaryInfo || "",
    });

    setShowForm(true);
    setError("");
    setMessage("");
  }

  async function handleSubmit(event) {
    event.preventDefault();

    try {
      setSaving(true);
      setError("");
      setMessage("");

      const foodData = {
        foodName: form.foodName.trim(),
        description: form.description.trim(),
        category: form.category.trim(),
        originalPriceCents: Math.round(
          Number(form.originalPrice) * 100
        ),
        discountedPriceCents: Math.round(
          Number(form.discountedPrice) * 100
        ),
        allergens: form.allergens.trim(),
        dietaryInfo: form.dietaryInfo.trim(),
      };

      if (editingFood) {
        await updateFood(editingFood.foodId, foodData);

        setMessage("Food listing updated successfully!");
      } else {
        await createFood({
          ...foodData,
          initialQuantity: Number(form.initialQuantity),
          preparedAt: form.preparedAt + ":00",
          collectionDeadline:
            form.collectionDeadline + ":00",
        });

        setMessage("Food listing added successfully!");
      }

      setShowForm(false);
      setEditingFood(null);
      setForm(emptyForm);

      await loadFoods();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function handleDeactivate(foodId) {
    const confirmed = window.confirm(
      "Are you sure you want to deactivate this food listing?"
    );

    if (!confirmed) return;

    try {
      setError("");
      setMessage("");

      await deactivateFood(foodId);

      setMessage("Food listing deactivated successfully!");

      await loadFoods();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="cafeteria-food-page">
      <header>
        <h1>Cafeteria Food Management</h1>

        <p>
          Manage your food listings and available surplus food.
        </p>
      </header>

      <section className="cafeteria-actions">
        <button onClick={loadFoods} disabled={loading}>
          {loading ? "Loading..." : "View My Listings"}
        </button>

        <button onClick={openAddForm}>
          Add New Food
        </button>
      </section>

      {message && (
        <p className="success-message">{message}</p>
      )}

      {error && (
        <p className="error-message">{error}</p>
      )}

      {showForm && (
        <section className="food-form">
          <h2>
            {editingFood ? "Edit Food Listing" : "Add New Food"}
          </h2>

          {editingFood && (
            <p>
              Quantity and preparation/collection times cannot
              be changed through the current backend update API.
            </p>
          )}

          <form onSubmit={handleSubmit}>
            <label>
              Food Name
              <input
                name="foodName"
                value={form.foodName}
                onChange={handleChange}
                required
              />
            </label>

            <label>
              Description
              <textarea
                name="description"
                value={form.description}
                onChange={handleChange}
                required
              />
            </label>

            <label>
              Category
              <input
                name="category"
                value={form.category}
                onChange={handleChange}
                required
              />
            </label>

            <label>
              Original Price (RM)
              <input
                type="number"
                name="originalPrice"
                min="0.01"
                step="0.01"
                value={form.originalPrice}
                onChange={handleChange}
                required
              />
            </label>

            <label>
              Discounted Price (RM)
              <input
                type="number"
                name="discountedPrice"
                min="0.01"
                step="0.01"
                value={form.discountedPrice}
                onChange={handleChange}
                required
              />
            </label>

            {!editingFood && (
              <>
                <label>
                  Initial Quantity
                  <input
                    type="number"
                    name="initialQuantity"
                    min="1"
                    step="1"
                    value={form.initialQuantity}
                    onChange={handleChange}
                    required
                  />
                </label>

                <label>
                  Preparation Time
                  <input
                    type="datetime-local"
                    name="preparedAt"
                    value={form.preparedAt}
                    onChange={handleChange}
                    required
                  />
                </label>

                <label>
                  Collection Deadline
                  <input
                    type="datetime-local"
                    name="collectionDeadline"
                    value={form.collectionDeadline}
                    onChange={handleChange}
                    required
                  />
                </label>
              </>
            )}

            <label>
              Allergens
              <input
                name="allergens"
                value={form.allergens}
                onChange={handleChange}
              />
            </label>

            <label>
              Dietary Information
              <input
                name="dietaryInfo"
                value={form.dietaryInfo}
                onChange={handleChange}
              />
            </label>

            <button type="submit" disabled={saving}>
              {saving
                ? "Saving..."
                : editingFood
                  ? "Save Changes"
                  : "Add Food"}
            </button>

            <button
              type="button"
              onClick={() => setShowForm(false)}
              disabled={saving}
            >
              Cancel
            </button>
          </form>
        </section>
      )}

      <section className="cafeteria-food-list">
        <h2>My Food Listings</h2>

        {loading ? (
          <p>Loading your food listings...</p>
        ) : foods.length === 0 ? (
          <p>
            No food listings loaded. Click "View My Listings"
            to retrieve your listings.
          </p>
        ) : (
          foods.map((food) => (
            <article
              className="food-card"
              key={food.foodId}
            >
              <h3>{food.foodName}</h3>

              <p>{food.description}</p>

              <p>Category: {food.category}</p>

              <p>
                Original Price:{" "}
                {formatPrice(food.originalPriceCents)}
              </p>

              <p>
                Discounted Price:{" "}
                {formatPrice(food.discountedPriceCents)}
              </p>

              <p>
                Initial Quantity: {food.initialQuantity}
              </p>

              <p>
                Available Quantity: {food.availableQuantity}
              </p>

              <p>
                Preparation Time: {formatDate(food.preparedAt)}
              </p>

              <p>
                Collection Deadline:{" "}
                {formatDate(food.collectionDeadline)}
              </p>

              <p>
                Status: <strong>{getStatus(food)}</strong>
              </p>

              <button
                onClick={() => openEditForm(food)}
                disabled={!food.active}
              >
                Edit
              </button>

              <button
                onClick={() => handleDeactivate(food.foodId)}
                disabled={!food.active}
              >
                Deactivate
              </button>
            </article>
          ))
        )}
      </section>
    </div>
  );
}

export default CafeteriaFoodPage;
