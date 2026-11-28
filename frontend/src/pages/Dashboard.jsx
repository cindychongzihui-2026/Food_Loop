
import "./Dashboard.css";

function Dashboard({ user, onLogout, onEditProfile, onChangePassword }) {
  return (
    <main className="dashboard-page">
      <section className="dashboard-card">
        <div className="dashboard-logo">FoodLoop</div>

        <h1>Welcome, {user?.name || "User"}!</h1>

        <p className="dashboard-description">
          Welcome to your FoodLoop dashboard.
        </p>

        <div className="dashboard-info">
          <p><strong>Name:</strong> {user?.name || "-"}</p>
          <p><strong>Email:</strong> {user?.email || "-"}</p>
          <p><strong>Role:</strong> {user?.role || "-"}</p>
        </div>

        <button onClick={onEditProfile}>Edit Profile</button>

        <button onClick={onChangePassword}>
          Change Password
        </button>

        <button onClick={onLogout}>Logout</button>
      </section>
    </main>
  );
}

export default Dashboard;
