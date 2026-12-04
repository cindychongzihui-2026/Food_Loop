
import { useState, useEffect } from "react";

import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";
import Profile from "./pages/Profile";
import ChangePassword from "./pages/ChangePassword";
import AdminDashboard from "./pages/admin/AdminDashboard";
import ReservationPage from "./pages/reservation/ReservationPage";
import NotificationPage from "./pages/notification/NotificationPage";

import AppLayout from "./components/AppLayout";

import {
  logout,
  getToken,
  getCurrentUser,
  clearToken,
} from "./services/api";

function App() {
  const [currentPage, setCurrentPage] = useState("login");
  const [currentUser, setCurrentUser] = useState(null);
  const [checkingAuth, setCheckingAuth] = useState(true);

  // Check existing login session
  useEffect(() => {
    async function checkLoginStatus() {
      const token = getToken();

      if (!token) {
        setCheckingAuth(false);
        return;
      }

      try {
        const user = await getCurrentUser();

        setCurrentUser(user);
        setCurrentPage("dashboard");
      } catch (error) {
        clearToken();
        setCurrentUser(null);
        setCurrentPage("login");
      } finally {
        setCheckingAuth(false);
      }
    }

    checkLoginStatus();
  }, []);

  // Login success
  function handleLoginSuccess(user) {
    setCurrentUser(user);
    setCurrentPage("dashboard");
  }

  // Profile update
  function handleProfileUpdate(updatedUser) {
    setCurrentUser(updatedUser);
    setCurrentPage("dashboard");
  }

  // Logout
  async function handleLogout() {
    try {
      await logout();
    } catch (error) {
      console.error("Logout error:", error);
    } finally {
      clearToken();
      setCurrentUser(null);
      setCurrentPage("login");
    }
  }

  // Navigation permission checks
  function handleNavigate(page) {
    if (!currentUser) {
      setCurrentPage("login");
      return;
    }

    const role = currentUser.role;

    if (
      page === "dashboard" ||
      page === "profile" ||
      page === "changePassword"
    ) {
      setCurrentPage(page);
      return;
    }

    if (
      (role === "STUDENT" || role === "CAFETERIA") &&
      (page === "reservations" || page === "notifications")
    ) {
      setCurrentPage(page);
    }
  }

  // Loading screen
  if (checkingAuth) {
    return (
      <div
        style={{
          minHeight: "100dvh",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          background: "var(--background)",
          color: "var(--primary)",
        }}
      >
        <p>Checking login status...</p>
      </div>
    );
  }

  // Public pages
  if (!currentUser) {
    if (currentPage === "register") {
      return (
        <Register
          onBackToLogin={() => setCurrentPage("login")}
        />
      );
    }

    return (
      <Login
        onGoToRegister={() => setCurrentPage("register")}
        onLoginSuccess={handleLoginSuccess}
      />
    );
  }

  // Protected page content
  let pageContent;

  switch (currentPage) {
    case "dashboard":
      if (currentUser.role === "ADMIN") {
        pageContent = (
          <AdminDashboard
            user={currentUser}
            onLogout={handleLogout}
          />
        );
      } else {
        pageContent = (
          <Dashboard
            user={currentUser}
            onLogout={handleLogout}
            onEditProfile={() => handleNavigate("profile")}
            onChangePassword={() => handleNavigate("changePassword")}
            onViewReservations={() => handleNavigate("reservations")}
            onViewNotifications={() => handleNavigate("notifications")}
          />
        );
      }
      break;

    case "reservations":
      if (
        currentUser.role === "STUDENT" ||
        currentUser.role === "CAFETERIA"
      ) {
        pageContent = (
          <ReservationPage
            role={currentUser.role}
            onBack={() => handleNavigate("dashboard")}
          />
        );
      }
      break;

    case "notifications":
      if (
        currentUser.role === "STUDENT" ||
        currentUser.role === "CAFETERIA"
      ) {
        pageContent = (
          <NotificationPage
            onBack={() => handleNavigate("dashboard")}
          />
        );
      }
      break;

    case "profile":
      pageContent = (
        <Profile
          user={currentUser}
          onBack={() => handleNavigate("dashboard")}
          onProfileUpdate={handleProfileUpdate}
        />
      );
      break;

    case "changePassword":
      pageContent = (
        <ChangePassword
          onBack={() => handleNavigate("dashboard")}
        />
      );
      break;

    default:
      break;
  }

  // Invalid or unavailable page
  if (!pageContent) {
    pageContent = (
      <div style={{ padding: "32px" }}>
        <h2>Page unavailable</h2>
        <p>This page is not available for your account.</p>

        <button
          type="button"
          onClick={() => handleNavigate("dashboard")}
        >
          Back to Dashboard
        </button>
      </div>
    );
  }

  // Shared layout for logged-in users
  return (
    <AppLayout
      user={currentUser}
      currentPage={currentPage}
      onNavigate={handleNavigate}
      onLogout={handleLogout}
    >
      {pageContent}
    </AppLayout>
  );
}

export default App;
