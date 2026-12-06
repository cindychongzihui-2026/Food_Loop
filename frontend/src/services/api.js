const API_BASE_URL = "http://localhost:8080/api";

// ========================================
// AUTHENTICATION TOKEN MANAGEMENT
// ========================================

export function getToken() {
  return localStorage.getItem("foodloop_token");
}

export function saveToken(token) {
  localStorage.setItem("foodloop_token", token);
}

export function removeToken() {
  localStorage.removeItem("foodloop_token");
}

export function getSavedUser() {
  const user = localStorage.getItem("foodloop_user");
  return user ? JSON.parse(user) : null;
}

export function saveUser(user) {
  localStorage.setItem("foodloop_user", JSON.stringify(user));
}

export function removeSavedUser() {
  localStorage.removeItem("foodloop_user");
}

// ========================================
// SHARED API REQUEST FUNCTION
// ========================================

async function apiRequest(endpoint, options = {}) {
  const token = getToken();

  const headers = {
    ...(options.body ? { "Content-Type": "application/json" } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...options.headers,
  };

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers,
  });

  let result;

  try {
    result = await response.json();
  } catch {
    throw new Error("Invalid response received from the server.");
  }

  if (!response.ok) {
    throw new Error(
      result?.error?.message || "Something went wrong. Please try again."
    );
  }

  return result.data;
}

// ========================================
// AUTHENTICATION
// ========================================

export async function registerUser(userData) {
  return apiRequest("/auth/register", {
    method: "POST",
    body: JSON.stringify(userData),
  });
}

export async function loginUser(email, password) {
  const data = await apiRequest("/auth/login", {
    method: "POST",
    body: JSON.stringify({ email, password }),
  });

  saveToken(data.token);
  saveUser(data.user);

  return data;
}

export async function logoutUser() {
  try {
    if (getToken()) {
      await apiRequest("/auth/logout", {
        method: "POST",
      });
    }
  } finally {
    removeToken();
    removeSavedUser();
  }
}

// ========================================
// USER PROFILE
// ========================================

export async function getCurrentUser() {
  const user = await apiRequest("/users/me");

  saveUser(user);

  return user;
}

export async function updateProfile(name) {
  const user = await apiRequest("/users/me", {
    method: "PATCH",
    body: JSON.stringify({ name }),
  });

  saveUser(user);

  return user;
}

export async function changePassword(oldPassword, newPassword) {
  return apiRequest("/users/me/password", {
    method: "POST",
    body: JSON.stringify({ oldPassword, newPassword }),
  });
}

// ========================================
// FOOD LISTINGS - STUDENT
// ========================================

export async function getFoods(filters = {}) {
  const params = new URLSearchParams();

  if (filters.query) {
    params.set("query", filters.query);
  }

  if (filters.category) {
    params.set("category", filters.category);
  }

  if (filters.sort) {
    params.set("sort", filters.sort);
  }

  const queryString = params.toString();

  return apiRequest(
    `/foods${queryString ? `?${queryString}` : ""}`
  );
}

export async function getFoodById(foodId) {
  return apiRequest(`/foods/${encodeURIComponent(foodId)}`);
}

// ========================================
// FOOD MANAGEMENT - CAFETERIA
// ========================================

export async function getCafeteriaFoods() {
  return apiRequest("/cafeteria/foods");
}

export async function createFood(foodData) {
  return apiRequest("/foods", {
    method: "POST",
    body: JSON.stringify(foodData),
  });
}

export async function updateFood(foodId, foodData) {
  return apiRequest(`/foods/${encodeURIComponent(foodId)}`, {
    method: "PATCH",
    body: JSON.stringify(foodData),
  });
}

export async function deactivateFood(foodId) {
  return apiRequest(`/foods/${encodeURIComponent(foodId)}`, {
    method: "DELETE",
  });
}

// ========================================
// RESERVATIONS - STUDENT
// ========================================

export async function createReservation(foodId, quantity) {
  return apiRequest("/reservations", {
    method: "POST",
    body: JSON.stringify({ foodId, quantity }),
  });
}

export async function getReservations() {
  return apiRequest("/reservations");
}

export async function cancelReservation(reservationId) {
  return apiRequest(
    `/reservations/${encodeURIComponent(reservationId)}/cancel`,
    {
      method: "POST",
    }
  );
}

// ========================================
// RESERVATIONS - CAFETERIA
// ========================================

export async function collectReservation(reservationId) {
  return apiRequest(
    `/reservations/${encodeURIComponent(reservationId)}/collect`,
    {
      method: "POST",
    }
  );
}