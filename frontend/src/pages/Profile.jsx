
import { useState } from "react";
import { updateProfile } from "../services/api";
import "./Profile.css";

function Profile({ user, onBack, onProfileUpdate, onChangePassword }) {
  const [name, setName] = useState(user?.name || "");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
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
      setSuccess("");

      const updatedUser = await updateProfile(name.trim());

      setSuccess("Profile updated successfully.");
      onProfileUpdate(updatedUser);
    } catch (err) {
      setError(err.message || "Failed to update profile.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="profile-page">
      <section className="profile-card">
        <div className="profile-logo">FoodLoop</div>

        <h1>Edit Profile</h1>
        <p className="profile-description">
          Update your personal information.
        </p>

        <form onSubmit={handleSubmit}>
          <label htmlFor="profile-name">Name</label>
          <input
            id="profile-name"
            type="text"
            value={name}
            onChange={(event) => setName(event.target.value)}
            required
          />

          <label htmlFor="profile-email">Email</label>
          <input
            id="profile-email"
            type="email"
            value={user?.email || ""}
            readOnly
          />

          <label htmlFor="profile-role">Role</label>
          <input
            id="profile-role"
            type="text"
            value={user?.role || ""}
            readOnly
          />

          {error && <p className="profile-error">{error}</p>}
          {success && <p className="profile-success">{success}</p>}

          <button type="submit" disabled={loading}>
            {loading ? "Saving..." : "Save Changes"}
          </button>

          <button
            type="button"
            className="profile-back-button"
            onClick={onBack}
          >
            Back to Dashboard
          </button>
        </form>
        <button
          type="button"
          onClick={onChangePassword}
        >
          Change Password
        </button>
      </section>
    </main>
  );
}

export default Profile;
