import StudentDashboard from "./StudentDashboard";
import CafeteriaDashboard from "./CafeteriaDashboard";

function Dashboard({
  user,
  onViewReservations,
  onViewImpact,
  onNavigate,
}) {
  if (user?.role === "STUDENT") {
    return (
      <StudentDashboard
        user={user}
        onViewReservations={onViewReservations}
        onViewImpact={onViewImpact}
      />
    );
  }

  if (user?.role === "CAFETERIA") {
    return (
      <CafeteriaDashboard
        user={user}
        onNavigate={onNavigate}
      />
    );
  }

  return <p>Dashboard unavailable.</p>;
}

export default Dashboard;