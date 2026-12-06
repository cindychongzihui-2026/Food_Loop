import { useState } from "react";
import { updateProfile } from "../services/api";
import "./Profile.css";

function Profile({
  user,
  onBack,
  onProfileUpdate,
  onChangePassword
}) {
  const [name, setName] = useState(user?.name || "");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();

    if (!name.trim()) {
      setError("Name cannot be empty.");
      return;
    }

    try {
      setLoading(true);
      setError("");

      const updatedUser = await updateProfile(name.trim());
      onProfileUpdate(updatedUser);

    } catch (err) {
      setError(err.message || "Failed to update profile.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="profile-page">

      <header className="profile-heading">
        <h1>My Profile</h1>
        <p>Manage your personal information and account settings.</p>
      </header>

      <section className="profile-hero">

        <div className="profile-cover" />

        <div className="profile-identity">

          <div className="profile-avatar">
            {user?.name?.charAt(0).toUpperCase() || "U"}
          </div>

          <div className="profile-identity-text">
            <h2>{user?.name}</h2>
            <p>{user?.email}</p>
            <span className="profile-role-badge">
              {user?.role}
            </span>
          </div>

        </div>
      </section>

      <div className="profile-grid">

        <section className="profile-panel">

          <h2>Personal Information</h2>
          <p className="profile-description">
            View and update your account details.
          </p>

          <form onSubmit={handleSubmit}>

            <div className="profile-fields">

              <div className="profile-field">
                <label htmlFor="profile-name">Full Name</label>
                <input
                  id="profile-name"
                  type="text"
                  value={name}
                  onChange={(event) =>
                    setName(event.target.value)
                  }
                  required
                />
              </div>

              <div className="profile-field">
                <label htmlFor="profile-email">Email Address</label>
                <input
                  id="profile-email"
                  type="email"
                  value={user?.email || ""}
                  readOnly
                />
              </div>

              {user?.role === "STUDENT" && (
                <div className="profile-field">
                  <label htmlFor="profile-matric">
                    Matric Number
                  </label>
                  <input
                    id="profile-matric"
                    value={user?.matricNo || ""}
                    readOnly
                  />
                </div>
              )}

              {user?.role === "CAFETERIA" && (
                <>
                  <div className="profile-field">
                    <label htmlFor="profile-cafeteria">
                      Cafeteria Name
                    </label>
                    <input
                      id="profile-cafeteria"
                      value={user?.cafeteriaName || ""}
                      readOnly
                    />
                  </div>

                  <div className="profile-field">
                    <label htmlFor="profile-location">
                      Location
                    </label>
                    <input
                      id="profile-location"
                      value={user?.location || ""}
                      readOnly
                    />
                  </div>
                </>
              )}

              <div className="profile-field">
                <label htmlFor="profile-role">Account Role</label>
                <input
                  id="profile-role"
                  value={user?.role || ""}
                  readOnly
                />
              </div>

            </div>

            {error && (
              <p className="profile-error" role="alert">
                {error}
              </p>
            )}

            <div className="profile-actions">
              <button
                type="submit"
                className="profile-primary-button"
                disabled={loading}
              >
                {loading ? "Saving..." : "Save Changes"}
              </button>
            </div>

          </form>

        </section>

        <aside className="profile-side">

          <section className="profile-panel">
            <h2>Account Security</h2>

            <p className="profile-description">
              Keep your FoodLoop account secure.
            </p>

            <button
              type="button"
              className="profile-secondary-button"
              onClick={onChangePassword}
            >
              Change Password
            </button>
          </section>

          <section className="profile-panel">
            <h2>Quick Navigation</h2>

            <button
              type="button"
              className="profile-secondary-button"
              onClick={onBack}
            >
              Back to Dashboard
            </button>
          </section>

        </aside>

      </div>

    </main>
  );
}

export default Profile;