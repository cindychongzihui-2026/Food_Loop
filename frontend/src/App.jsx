
import { useState, useEffect } from "react";
import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";
import Profile from "./pages/Profile";
import ChangePassword from "./pages/ChangePassword";
import AdminDashboard from "./pages/admin/AdminDashboard";
import { logout, getToken, getCurrentUser, clearToken } from "./services/api";
import ReservationPage from "./pages/reservation/ReservationPage";
import NotificationPage from "./pages/notification/NotificationPage";

function App() {
  const [currentPage, setCurrentPage] = useState("login");
  const [currentUser, setCurrentUser] = useState(null);
  const [checkingAuth, setCheckingAuth] = useState(true);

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

  function handleLoginSuccess(user) {
    setCurrentUser(user);
    setCurrentPage("dashboard");
  }

  function handleProfileUpdate(updatedUser) {
    setCurrentUser(updatedUser);
    setCurrentPage("dashboard");
  }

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

  if (checkingAuth) {
    return <p>Checking login status...</p>;
  }

  return (
    <>
      {currentPage === "login" && (
        <Login
          onGoToRegister={() => setCurrentPage("register")}
          onLoginSuccess={handleLoginSuccess}
        />
      )}

      {currentPage === "register" && (
        <Register onBackToLogin={() => setCurrentPage("login")} />
      )}

      {currentPage === "dashboard" && currentUser?.role === "ADMIN" && (
        <AdminDashboard
          user={currentUser}
          onLogout={handleLogout}
        />
      )}

      {currentPage === "dashboard" &&
        currentUser &&
        currentUser.role !== "ADMIN" && (
          <Dashboard
            user={currentUser}
            onLogout={handleLogout}
            onEditProfile={() => setCurrentPage("profile")}
            onChangePassword={() => setCurrentPage("changePassword")}
            onViewReservations={() => setCurrentPage("reservations")}
            onViewNotifications={() => setCurrentPage("notifications")}
          />
        )}

      {currentPage === "reservations" &&
        currentUser &&
        (currentUser.role === "STUDENT" ||
          currentUser.role === "CAFETERIA") && (
          <ReservationPage
            role={currentUser.role}
            onBack={() => setCurrentPage("dashboard")}
          />
        )}

      {currentPage === "notifications" &&
        currentUser &&
        (currentUser.role === "STUDENT" ||
          currentUser.role === "CAFETERIA") && (
          <NotificationPage
            onBack={() => setCurrentPage("dashboard")}
          />
        )}

      {currentPage === "profile" && currentUser && (
        <Profile
          user={currentUser}
          onBack={() => setCurrentPage("dashboard")}
          onProfileUpdate={handleProfileUpdate}
        />
      )}

      {currentPage === "changePassword" && currentUser && (
        <ChangePassword
          onBack={() => setCurrentPage("dashboard")}
        />
      )}
    </>
  );
}

export default App;
