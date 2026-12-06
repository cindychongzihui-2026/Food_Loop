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

// Member 4: Sustainability and AI
import WasteTracking from "./pages/impact/WasteTracking.jsx";
import WasteHistory from "./pages/impact/WasteHistory.jsx";
import SustainabilityReport from "./pages/impact/SustainabilityReport.jsx";
import StudentImpact from "./pages/impact/StudentImpact.jsx";
import CafeteriaImpact from "./pages/impact/CafeteriaImpact.jsx";
import AIAdvisor from "./pages/ai/AIAdvisor.jsx";
import ExploreFood from "./pages/food/ExploreFood";
import FoodManagement from "./pages/food/FoodManagement";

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

  // Listen for invalid or expired sessions
  useEffect(() => {

    function handleSessionExpired() {
      clearToken();
      setCurrentUser(null);
      setCurrentPage("login");
    }

    window.addEventListener(
      "foodloop:session-expired",
      handleSessionExpired
    );

    return () => {
      window.removeEventListener(
        "foodloop:session-expired",
        handleSessionExpired
      );
    };

  }, []);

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

  // Return to login after changing password
  function handlePasswordChanged() {
    clearToken();
    setCurrentUser(null);
    setCurrentPage("login");
  }

  // Navigation permission checks
  function canAccessPage(page, role) {
    const commonPages = [
      "dashboard",
      "profile",
      "changePassword",
      "impact-dashboard",
    ];

    if (role === "STUDENT" && page === "explore-food") {
      return true;
    }

    if (commonPages.includes(page)) {
      return true;
    }

    if (role === "STUDENT" || role === "CAFETERIA") {
      if (
        page === "reservations" ||
        page === "notifications"
      ) {
        return true;
      }
    }

    if (role === "CAFETERIA") {
      const cafeteriaPages = [
        "food-management",
        "waste-add",
        "waste-history",
        "sustainability-report",
        "ai-advisor",
      ];

      if (cafeteriaPages.includes(page)) {
        return true;
      }
    }

    if (
      role === "ADMIN" &&
      page === "sustainability-report"
    ) {
      return true;
    }

    return false;
  }

  function handleNavigate(page) {
    if (!currentUser) {
      setCurrentPage("login");
      return;
    }

    if (canAccessPage(page, currentUser.role)) {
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

  const role = currentUser.role;
  const token = getToken();

  // Protected page content
  let pageContent;

  if (canAccessPage(currentPage, role)) {
    switch (currentPage) {
      case "dashboard":
        if (role === "ADMIN") {
          pageContent = (
            <AdminDashboard
              user={currentUser}
              onNavigate={handleNavigate}
            />
          );
        } else {
          pageContent = (
            <Dashboard
              user={currentUser}
              onLogout={handleLogout}
              onEditProfile={() =>
                handleNavigate("profile")
              }
              onChangePassword={() =>
                handleNavigate("changePassword")
              }
              onViewReservations={() =>
                handleNavigate("reservations")
              }
              onViewNotifications={() =>
                handleNavigate("notifications")
              }
              onViewImpact={() =>
                handleNavigate("impact-dashboard")
              }
              onNavigate={handleNavigate}
            />
          );
        }
        break;

      case "explore-food":
        pageContent = (
          <ExploreFood onNavigate={handleNavigate} />
        );
        break;

      case "food-management":
        pageContent = <FoodManagement />;
        break;

      case "reservations":
        pageContent = (
          <ReservationPage
            role={role}
            onBack={() => handleNavigate("dashboard")}
          />
        );
        break;

      case "notifications":
        pageContent = (
          <NotificationPage
            onBack={() => handleNavigate("dashboard")}
          />
        );
        break;

      case "profile":
        pageContent = (
          <Profile
            user={currentUser}
            onBack={() => handleNavigate("dashboard")}
            onProfileUpdate={handleProfileUpdate}
            onChangePassword={() =>
              handleNavigate("changePassword")
            }
          />
        );
        break;

      case "changePassword":
        pageContent = (
          <ChangePassword
            onBack={() => handleNavigate("dashboard")}
            onPasswordChanged={handlePasswordChanged}
          />
        );
        break;

      // Member 4: Sustainability dashboard
      case "impact-dashboard":
        pageContent =
          role === "STUDENT" ? (
            <StudentImpact
              token={token}
              role={role}
            />
          ) : (
            <CafeteriaImpact
              token={token}
              role={role}
            />
          );
        break;

      // Member 4: Waste tracking
      case "waste-add":
        pageContent = (
          <WasteTracking token={token} />
        );
        break;

      // Member 4: Waste history
      case "waste-history":
        pageContent = (
          <WasteHistory token={token} />
        );
        break;

      // Member 4: Sustainability report
      case "sustainability-report":
        pageContent = (
          <SustainabilityReport token={token} />
        );
        break;

      // Member 4: AI advisor
      case "ai-advisor":
        pageContent = (
          <AIAdvisor token={token} />
        );
        break;

      default:
        break;
    }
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