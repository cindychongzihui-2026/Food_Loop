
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
import WasteTracking from "./pages/impact/WasteTracking.jsx";
import WasteHistory from "./pages/impact/WasteHistory.jsx";
import SustainabilityReport from "./pages/impact/SustainabilityReport.jsx";
import StudentImpact from "./pages/impact/StudentImpact.jsx";
import CafeteriaImpact from "./pages/impact/CafeteriaImpact.jsx";
import AIAdvisor from "./pages/ai/AIAdvisor.jsx";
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
            {currentPage === "dashboard" && currentUser?.role === "CAFETERIA" && (
        <nav aria-label="Waste tracking">
          <button onClick={() => setCurrentPage("waste-add")}>Record waste</button>
          <button onClick={() => setCurrentPage("waste-history")}>Waste history</button>
          <button onClick={() => setCurrentPage("sustainability-report")}>
  Sustainability report
</button>
        </nav>
      )}

      {currentUser?.role === "CAFETERIA" && currentPage === "waste-add" && (
        <>
          <button onClick={() => setCurrentPage("dashboard")}>Back to dashboard</button>
          <WasteTracking token={getToken()} />
        </>
      )}

            {currentUser?.role === "CAFETERIA" && currentPage === "waste-history" && (
        <>
          <button onClick={() => setCurrentPage("dashboard")}>Back to dashboard</button>
          <WasteHistory token={getToken()} />
        </>
      )}

      {currentUser?.role === "CAFETERIA" && currentPage === "sustainability-report" && (
        <>
          <button onClick={() => setCurrentPage("dashboard")}>Back to dashboard</button>
          <SustainabilityReport token={getToken()} />
        </>
      )}
      {currentPage === "dashboard" && currentUser && (
        <nav aria-label="Sustainability">
          <button onClick={() => setCurrentPage("impact-dashboard")}>Sustainability dashboard</button>
          {currentUser.role === "CAFETERIA" && (
            <button onClick={() => setCurrentPage("ai-advisor")}>AI Waste Advisor</button>
          )}
        </nav>
      )}

      {currentUser && currentPage === "impact-dashboard" && (
        <>
          <button onClick={() => setCurrentPage("dashboard")}>Back to dashboard</button>
          {currentUser.role === "STUDENT"
            ? <StudentImpact token={getToken()} />
            : <CafeteriaImpact token={getToken()} />}
        </>
      )}

      {currentUser?.role === "CAFETERIA" && currentPage === "ai-advisor" && (
        <>
          <button onClick={() => setCurrentPage("dashboard")}>Back to dashboard</button>
          <AIAdvisor token={getToken()} />
        </>
      )}
    </>
  );
}

export default App;
