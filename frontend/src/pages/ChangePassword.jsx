
import { useState } from "react";
import { changePassword } from "../services/api";
import "./ChangePassword.css";

function ChangePassword({ onBack, onPasswordChanged }) {
  const [oldPassword, setOldPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");

  const [showOldPassword, setShowOldPassword] = useState(false);
  const [showNewPassword, setShowNewPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);

  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();

    if (newPassword !== confirmPassword) {
      setError("New passwords do not match.");
      return;
    }

    if (newPassword.length < 8) {
      setError("New password must be at least 8 characters.");
      return;
    }

    if (oldPassword === newPassword) {
      setError("New password must be different from current password.");
      return;
    }

    try {
      setLoading(true);
      setError("");

      await changePassword(oldPassword, newPassword);

      setOldPassword("");
      setNewPassword("");
      setConfirmPassword("");

      // Clear the old session and return to Login.
      onPasswordChanged();
    } catch (err) {
      setError(err.message || "Failed to change password.");
    } finally {
      setLoading(false);
    }
  }

  function PasswordEye({ visible, onToggle }) {
    return (
      <button
        type="button"
        className="password-toggle"
        aria-label={visible ? "Hide password" : "Show password"}
        title={visible ? "Hide password" : "Show password"}
        onClick={onToggle}
      >
        <svg
          xmlns="http://www.w3.org/2000/svg"
          width="20"
          height="20"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="2"
          strokeLinecap="round"
          strokeLinejoin="round"
        >
          {visible ? (
            <>
              <path d="m3 3 18 18" />
              <path d="M10.6 10.6a2 2 0 0 0 2.8 2.8" />
              <path d="M9.9 5.2A11 11 0 0 1 12 5c6.4 0 10 7 10 7a14 14 0 0 1-4 4.8" />
              <path d="M6.2 6.2A14 14 0 0 0 2 12s3.6 7 10 7a10 10 0 0 0 4.2-.9" />
            </>
          ) : (
            <>
              <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7-10-7-10-7Z" />
              <circle cx="12" cy="12" r="3" />
            </>
          )}
        </svg>
      </button>
    );
  }

  return (
    <main className="change-password-page">
      <section className="change-password-card">
        <div className="change-password-logo">FoodLoop</div>

        <h1>Change Password</h1>
        <p className="change-password-description">
          Create a new password for your account.
        </p>

        <form onSubmit={handleSubmit}>
          <label htmlFor="old-password">Current Password</label>
          <div className="password-input-wrapper">
            <input
              id="old-password"
              type={showOldPassword ? "text" : "password"}
              value={oldPassword}
              onChange={(event) => setOldPassword(event.target.value)}
              required
            />
            <PasswordEye
              visible={showOldPassword}
              onToggle={() => setShowOldPassword(!showOldPassword)}
            />
          </div>

          <label htmlFor="new-password">New Password</label>
          <div className="password-input-wrapper">
            <input
              id="new-password"
              type={showNewPassword ? "text" : "password"}
              value={newPassword}
              onChange={(event) => setNewPassword(event.target.value)}
              required
            />
            <PasswordEye
              visible={showNewPassword}
              onToggle={() => setShowNewPassword(!showNewPassword)}
            />
          </div>

          <label htmlFor="confirm-password">Confirm New Password</label>
          <div className="password-input-wrapper">
            <input
              id="confirm-password"
              type={showConfirmPassword ? "text" : "password"}
              value={confirmPassword}
              onChange={(event) => setConfirmPassword(event.target.value)}
              required
            />
            <PasswordEye
              visible={showConfirmPassword}
              onToggle={() => setShowConfirmPassword(!showConfirmPassword)}
            />
          </div>

          {error && <p className="password-error">{error}</p>}

          <button type="submit" disabled={loading}>
            {loading ? "Saving..." : "Change Password"}
          </button>

          <button
            type="button"
            className="password-back-button"
            onClick={onBack}
          >
            Back to Dashboard
          </button>
        </form>
      </section>
    </main>
  );
}

export default ChangePassword;