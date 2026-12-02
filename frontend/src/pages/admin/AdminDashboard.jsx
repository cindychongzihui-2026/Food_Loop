import { useEffect, useState } from "react";
import { getAllUsers, updateUserStatus } from "../../services/api";
import "./AdminDashboard.css";

function AdminDashboard({ user, onLogout }) {
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [updatingId, setUpdatingId] = useState(null);

  async function loadUsers() {
    setLoading(true);
    setError("");

    try {
      const data = await getAllUsers();
      setUsers(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message || "Failed to load users.");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadUsers();
  }, []);

  async function handleStatusChange(targetUser) {
    const newStatus = !targetUser.active;

    setUpdatingId(targetUser.userId);
    setError("");

    try {
      const updatedUser = await updateUserStatus(
        targetUser.userId,
        newStatus
      );

      setUsers((currentUsers) =>
        currentUsers.map((item) =>
          item.userId === targetUser.userId ? updatedUser : item
        )
      );
    } catch (err) {
      setError(err.message || "Failed to update user status.");
    } finally {
      setUpdatingId(null);
    }
  }

  const activeCount = users.filter((item) => item.active).length;
  const inactiveCount = users.length - activeCount;

  return (
    <main className="admin-page">
      <header className="admin-header">
        <div>
          <div className="admin-logo">FoodLoop</div>
          <span className="admin-label">ADMIN PANEL</span>
        </div>

        <button className="admin-logout" onClick={onLogout}>
          Logout
        </button>
      </header>

      <section className="admin-content">
        <div className="admin-heading">
          <div>
            <h1>User Management</h1>
            <p>View and manage FoodLoop users.</p>
          </div>

          <button
            className="admin-refresh"
            onClick={loadUsers}
            disabled={loading}
          >
            {loading ? "Loading..." : "Refresh"}
          </button>
        </div>

        <div className="admin-stats">
          <div className="admin-stat-card">
            <span>Total Users</span>
            <strong>{users.length}</strong>
          </div>

          <div className="admin-stat-card">
            <span>Active Users</span>
            <strong>{activeCount}</strong>
          </div>

          <div className="admin-stat-card">
            <span>Inactive Users</span>
            <strong>{inactiveCount}</strong>
          </div>
        </div>

        <section className="admin-users-card">
          <h2>All Users</h2>

          {error && <p className="admin-error">{error}</p>}

          {loading ? (
            <p className="admin-message">Loading users...</p>
          ) : users.length === 0 ? (
            <p className="admin-message">No users found.</p>
          ) : (
            <div className="admin-table-wrapper">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Email</th>
                    <th>Role</th>
                    <th>Status</th>
                    <th>Action</th>
                  </tr>
                </thead>

                <tbody>
                  {users.map((item) => (
                    <tr key={item.userId}>
                      <td>{item.name}</td>
                      <td>{item.email}</td>
                      <td>
                        <span className="admin-role">
                          {item.role}
                        </span>
                      </td>
                      <td>
                        <span
                          className={
                            item.active
                              ? "admin-status active"
                              : "admin-status inactive"
                          }
                        >
                          {item.active ? "Active" : "Inactive"}
                        </span>
                      </td>
                      <td>
                        <button
                          className={
                            item.active
                              ? "admin-action deactivate"
                              : "admin-action activate"
                          }
                          onClick={() => handleStatusChange(item)}
                          disabled={
                            updatingId === item.userId ||
                            item.userId === user?.userId
                          }
                          title={
                            item.userId === user?.userId
                              ? "You cannot change your own status"
                              : ""
                          }
                        >
                          {updatingId === item.userId
                            ? "Updating..."
                            : item.userId === user?.userId
                              ? "Current Admin"
                              : item.active
                                ? "Deactivate"
                                : "Activate"}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </section>
    </main>
  );
}

export default AdminDashboard;
