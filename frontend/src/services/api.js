const API_BASE_URL = `${window.location.origin}/api`;

const TOKEN_KEY = "foodloop_token";

// Get saved login token
export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

// Save login token
function saveToken(token) {
  localStorage.setItem(TOKEN_KEY, token);
}

// Remove login token
export function clearToken() {
  localStorage.removeItem(TOKEN_KEY);
}

// Handle invalid or expired sessions globally
export function handleInvalidSession(response, result, requestToken) {
  if (
    response.status === 401 &&
    result?.error?.code === "INVALID_SESSION"
  ) {
    // Ignore an outdated response from an earlier session.
    if (requestToken && getToken() === requestToken) {
      clearToken();

      window.dispatchEvent(
        new Event("foodloop:session-expired")
      );
    }
  }
}

// Common API request function
async function request(endpoint, options = {}) {
  const headers = {
    Accept: "application/json",
    ...options.headers,
  };

  if (options.body) {
    headers["Content-Type"] = "application/json";
  }

  const token = getToken();

  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers,
  });

  const text = await response.text();

  let result = null;

  if (text) {
    try {
      result = JSON.parse(text);
    } catch {
      throw new Error("Invalid response from server");
    }
  }

  if (!response.ok) {
    handleInvalidSession(response, result, token);
    const error = new Error(
      result?.error?.message || "Something went wrong"
    );

    error.code = result?.error?.code || "UNKNOWN_ERROR";
    error.status = response.status;

    throw error;
  }

  return result?.data;
}

// Authentication APIs
export async function register(userData) {
  return request("/auth/register", {
    method: "POST",
    body: JSON.stringify(userData),
  });
}

export async function login(email, password) {
  const data = await request("/auth/login", {
    method: "POST",
    body: JSON.stringify({ email, password }),
  });

  if (!data?.token) {
    throw new Error("Login response does not contain a token");
  }

  saveToken(data.token);

  return data;
}

export async function logout() {
  try {
    return await request("/auth/logout", {
      method: "POST",
    });
  } finally {
    clearToken();
  }
}

// User profile APIs
export async function getCurrentUser() {
  return request("/users/me");
}

export async function updateProfile(name) {
  return request("/users/me", {
    method: "PATCH",
    body: JSON.stringify({ name }),
  });
}

export async function changePassword(oldPassword, newPassword) {
  return request("/users/me/password", {
    method: "POST",
    body: JSON.stringify({ oldPassword, newPassword }),
  });
}

// Admin APIs
export async function getAllUsers() {
  return request("/admin/users");
}

export async function updateUserStatus(id, active) {
  return request(`/admin/users/${encodeURIComponent(id)}`, {
    method: "PATCH",
    body: JSON.stringify({ active }),
  });
}

// Reservation APIs
export async function getReservations() {
  return request("/reservations");
}

export async function collectReservation(reservationId) {
  return request(
    `/reservations/${encodeURIComponent(reservationId)}/collect`,
    {
      method: "POST",
    }
  );
}

export function createReservation(foodId, quantity) {
  return request("/reservations", {
    method: "POST",
    body: JSON.stringify({
      foodId: foodId,
      quantity: quantity
    })
  });
}

export function cancelReservation(reservationId) {
  return request(
    `/reservations/${encodeURIComponent(reservationId)}/cancel`,
    {
      method: "POST"
    }
  );
}

// Notification APIs
export async function getNotifications() {
  return request("/notifications");
}

export async function markNotificationRead(notificationId) {
  return request(
    `/notifications/${encodeURIComponent(notificationId)}/read`,
    {
      method: "PATCH",
    }
  );
}
// Student dashboard overview
export async function getReservationOverview() {
  return request("/reservations/overview");
}
// Admin dashboard overview
export async function getAdminOverview() {
  return request("/admin/users/overview");
}
// Food Management APIs

export function getFoods(
  query = "",
  category = "",
  sort = "deadlineAsc",
  cafeteriaId = "",
  minPriceCents = "",
  maxPriceCents = ""
) {
  const params = new URLSearchParams({
    query,
    category,
    sort,
    cafeteriaId,
    minPriceCents,
    maxPriceCents
  });

  return request(`/foods?${params.toString()}`);
}

export function getCafeteriaOptions() {
  return request("/foods/cafeterias");
}

export function getFoodById(foodId) {
  return request(
    `/foods/${encodeURIComponent(foodId)}`
  );
}

export function getCafeteriaFoods() {
  return request("/cafeteria/foods");
}

export function createFood(foodData) {
  return request("/foods", {
    method: "POST",
    body: JSON.stringify(foodData)
  });
}

export function updateFood(foodId, foodData) {
  return request(
    `/foods/${encodeURIComponent(foodId)}`,
    {
      method: "PATCH",
      body: JSON.stringify(foodData)
    }
  );
}

export function deactivateFood(foodId) {
  return request(
    `/foods/${encodeURIComponent(foodId)}`,
    {
      method: "DELETE"
    }
  );
}

export function getCafeteriaFoodOverview(
  query = "",
  status = ""
) {
  const params = new URLSearchParams({
    query,
    status
  });

  return request(
    `/cafeteria/foods/overview?${params.toString()}`
  );
}

// Food Image APIs

export function getFoodImageUrl(imageUrl) {
  if (!imageUrl) return null;

  return new URL(imageUrl, API_BASE_URL).href;
}

export async function uploadFoodImage(foodId, file) {

  const token = getToken();

  const response = await fetch(
    `${API_BASE_URL}/food-images/${encodeURIComponent(foodId)}`,
    {
      method: "POST",
      headers: {
        "Content-Type": file.type || "application/octet-stream",
        ...(token
          ? { Authorization: `Bearer ${token}` }
          : {})
      },
      body: file
    }
  );

  const result = await response.json();

  if (!response.ok) {

    handleInvalidSession(response, result, token);

    const error = new Error(
      result?.error?.message || "Failed to upload image."
    );

    error.code = result?.error?.code;
    error.status = response.status;

    throw error;
  }

  return result.data;
}
export function getReservationHistory(
  query = "",
  status = "ALL"
) {
  const params = new URLSearchParams({
    query,
    status
  });

  return request(
    `/reservations/history?${params.toString()}`
  );
}

export function getNotificationOverview(filter = "ALL") {

  const params = new URLSearchParams({
    filter
  });

  return request(
    `/notifications/overview?${params.toString()}`
  );
}

export function markAllNotificationsRead() {

  return request("/notifications/read-all", {
    method: "PATCH"
  });
}
export function getNavigationBadges() {
  return request("/navigation/badges");
}

export function markOrdersSeen(version) {
  return request("/navigation/orders-seen", {
    method: "PATCH",
    body: JSON.stringify({ version })
  });
}