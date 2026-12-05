import { useEffect, useState } from "react";

import {
  getToken,
  getAdminOverview,
  updateUserStatus,
} from "../../services/api";

import {
  getImpactSummary,
} from "../../services/impactService";

import { NavIcon } from "../../components/Navbar";

import "../StudentDashboard.css";
import "../CafeteriaDashboard.css";
import "./AdminDashboard.css";

const currency = new Intl.NumberFormat("en-MY", {
  style: "currency",
  currency: "MYR",
});

function StatCard({ icon, label, value, description }) {
  return (
    <article className="sd-stat-card">

      <div className="sd-stat-heading">

        <span className="sd-stat-icon">
          <NavIcon name={icon} size={22} />
        </span>

        <span>{label}</span>

      </div>

      <h2>{value ?? "—"}</h2>

      <p>{description}</p>

    </article>
  );
}

function AdminDashboard({ user, onNavigate }) {
  const [overview, setOverview] = useState(null);
  const [impact, setImpact] = useState(null);

  const [loading, setLoading] = useState(true);

  const [userError, setUserError] = useState("");
  const [impactError, setImpactError] = useState("");
  const [actionError, setActionError] = useState("");

  const [success, setSuccess] = useState("");
  const [updatingId, setUpdatingId] = useState(null);

  async function loadDashboard() {
    setLoading(true);
    setUserError("");
    setImpactError("");

    try {
      const [userResult, impactResult] =
        await Promise.allSettled([
          getAdminOverview(),
          getImpactSummary(getToken()),
        ]);

      if (userResult.status === "fulfilled") {
        setOverview(userResult.value);
      } else {
        setOverview(null);

        setUserError(
          userResult.reason?.message
          || "Could not load users."
        );
      }

      if (impactResult.status === "fulfilled") {
        setImpact(impactResult.value);
      } else {
        setImpact(null);

        setImpactError(
          impactResult.reason?.message
          || "Could not load sustainability data."
        );
      }

    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadDashboard();
  }, []);

  async function handleStatusChange(targetUser) {

    if (
      updatingId !== null
      || targetUser.userId === user?.userId
    ) {
      return;
    }

    const newStatus = !targetUser.active;

    const action = newStatus
      ? "activate"
      : "deactivate";

    const confirmed = window.confirm(
      `Are you sure you want to ${action} ${targetUser.name}'s account?`
    );

    if (!confirmed) {
      return;
    }

    setUpdatingId(targetUser.userId);
    setActionError("");
    setSuccess("");

    try {

      await updateUserStatus(
        targetUser.userId,
        newStatus
      );

      setSuccess(
        `Account ${newStatus ? "activated" : "deactivated"
        } successfully.`
      );

      // Reload statistics from Java after updating.
      await loadDashboard();

    } catch (error) {

      setActionError(
        error.message
        || "Failed to update user status."
      );

    } finally {

      setUpdatingId(null);
    }
  }

  const users = overview?.users || [];

  return (
    <main className="sd-page ad-page">

      {/* Welcome Header */}

      <header className="sd-header">

        <div>

          <span className="sd-eyebrow">
            ADMIN WORKSPACE
          </span>

          <h1>System overview</h1>

          <p>
            Manage users and monitor
            campus sustainability.
          </p>

        </div>

        <button
          type="button"
          className="sd-primary-button"
          onClick={loadDashboard}
          disabled={
            loading || updatingId !== null
          }
        >
          <NavIcon name="history" size={18} />

          {loading ? "Refreshing..." : "Refresh"}

        </button>

      </header>

      {loading && (
        <div className="sd-message" role="status">
          Loading system overview...
        </div>
      )}

      {userError && (
        <div className="sd-error" role="alert">
          {userError}
        </div>
      )}

      {/* User Statistics */}

      <section className="cd-stats-grid">

        <StatCard
          icon="user"
          label="Total users"
          value={overview?.totalUsers}
          description="All registered accounts"
        />

        <StatCard
          icon="user"
          label="Students"
          value={overview?.studentCount}
          description="Registered student accounts"
        />

        <StatCard
          icon="home"
          label="Cafeterias"
          value={overview?.cafeteriaCount}
          description="Registered cafeterias"
        />

        <StatCard
          icon="user"
          label="Active accounts"
          value={overview?.activeUsers}
          description={
            overview
              ? `${overview.inactiveUsers} inactive account(s)`
              : "Account status unavailable"
          }
        />

      </section>

      {/* Campus Sustainability */}

      <section className="sd-card">

        <div className="sd-section-heading">

          <div>
            <h2>Campus sustainability</h2>

            <p>
              FoodLoop's overall environmental
              and financial impact
            </p>
          </div>

          <button
            type="button"
            className="sd-text-button"
            onClick={() =>
              onNavigate("impact-dashboard")
            }
          >
            View impact
          </button>

        </div>

        {impactError && (
          <p className="ad-error-text" role="alert">
            {impactError}
          </p>
        )}

        <div className="ad-impact-grid">

          <article className="ad-impact-card">

            <span className="sd-stat-icon">
              <NavIcon name="impact" />
            </span>

            <div>
              <p>Meals rescued</p>

              <strong>
                {impact?.mealsRescued ?? "—"}
              </strong>
            </div>

          </article>

          <article className="ad-impact-card">

            <span className="sd-stat-icon">
              <NavIcon name="report" />
            </span>

            <div>
              <p>Student savings</p>

              <strong>
                {impact
                  ? currency.format(
                    impact.moneySavedCents / 100
                  )
                  : "—"
                }
              </strong>
            </div>

          </article>

          <article className="ad-impact-card">

            <span className="sd-stat-icon">
              <NavIcon name="waste" />
            </span>

            <div>
              <p>Recorded food waste</p>

              <strong>
                {Number.isFinite(
                  impact?.recordedWasteKg
                )
                  ? `${impact.recordedWasteKg.toFixed(2)} kg`
                  : "—"
                }
              </strong>
            </div>

          </article>

        </div>

        <div className="ad-report-action">

          <button
            type="button"
            className="sd-primary-button"
            onClick={() =>
              onNavigate("sustainability-report")
            }
          >
            <NavIcon name="report" size={18} />

            Sustainability report

          </button>

        </div>

      </section>

      {/* User Management */}

      <section className="sd-card">

        <div className="sd-section-heading">

          <div>

            <h2>User management</h2>

            <p>
              Manage account access
              across FoodLoop.
            </p>

          </div>

          {overview && (
            <span className="ad-user-count">
              {overview.totalUsers} users
            </span>
          )}

        </div>

        {actionError && (
          <div className="ad-feedback error" role="alert">
            {actionError}
          </div>
        )}

        {success && (
          <div className="ad-feedback success" role="status">
            {success}
          </div>
        )}

        {overview && users.length === 0 && (
          <div className="sd-empty">
            <h3>No users found</h3>
          </div>
        )}

        {users.length > 0 && (

          <div className="sd-table-wrapper">

            <table className="sd-table ad-table">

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

                {users.map(item => (

                  <tr key={item.userId}>

                    <td>

                      <div className="ad-user-cell">

                        <span className="ad-avatar">

                          {(item.name || "U")
                            .charAt(0)
                            .toUpperCase()}

                        </span>

                        <strong>
                          {item.name}
                        </strong>

                      </div>

                    </td>

                    <td>{item.email}</td>

                    <td>

                      <span className="ad-role">
                        {item.role}
                      </span>

                    </td>

                    <td>

                      <span
                        className={`sd-status ${item.active
                            ? "collected"
                            : "expired"
                          }`}
                      >
                        {item.active
                          ? "Active"
                          : "Inactive"}
                      </span>

                    </td>

                    <td>

                      {item.userId === user?.userId ? (

                        <span className="ad-current">
                          Current admin
                        </span>

                      ) : (

                        <button
                          type="button"
                          className={`ad-account-button ${item.active
                              ? "deactivate"
                              : "activate"
                            }`}
                          disabled={
                            loading
                            || updatingId !== null
                          }
                          onClick={() =>
                            handleStatusChange(item)
                          }
                        >
                          {updatingId === item.userId
                            ? "Updating..."
                            : item.active
                              ? "Deactivate"
                              : "Activate"}
                        </button>

                      )}

                    </td>

                  </tr>

                ))}

              </tbody>

            </table>

          </div>

        )}

      </section>

      {/* Information Panel */}

      <section className="sd-tip">

        <span className="sd-tip-icon">
          <NavIcon name="user" size={25} />
        </span>

        <div>

          <h3>Responsible account management</h3>

          <p>
            Deactivate accounts when access needs
            to be restricted. Account information
            is retained in the system.
          </p>

        </div>

      </section>

    </main>
  );
}

export default AdminDashboard;