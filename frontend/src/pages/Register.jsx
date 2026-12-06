
import { useState } from "react";
import { register } from "../services/api";
import umLogo from "../assets/UMLOGO.webp";
import fsktmLogo from "../assets/FSKTMlogo.webp";
import loginBanner from "../assets/loginbanner.png";
import "./Register.css";

function Register({ onBackToLogin }) {
  const [role, setRole] = useState("student");
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [matricNo, setMatricNo] = useState("");
  const [location, setLocation] = useState("");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [loading, setLoading] = useState(false);

  function handleRoleChange(newRole) {
    if (newRole === role) {
      return;
    }

    setRole(newRole);
    setName("");
    setError("");
    setSuccess("");
  }

  async function handleSubmit(event) {
    event.preventDefault();

    setError("");
    setSuccess("");
    setLoading(true);

    const userData = {
      role,
      email,
      password,
    };

    if (role === "student") {
      userData.name = name;
      userData.matricNo = matricNo;
    } else {
      userData.name = name;
      userData.cafeteriaName = name;
      userData.location = location;
    }

    try {
      await register(userData);
      setSuccess("Registration successful! You can now log in.");
      setPassword("");
    } catch (err) {
      setError(err.message || "Registration failed. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="register-page">

      {/* Custom FoodLoop Banner */}
      <section className="register-banner-section">
        <img
          src={loginBanner}
          alt="FoodLoop of Universiti Malaya. Good food, less waste, greener campus."
          className="register-banner-image"
        />
      </section>

      {/* Registration Form */}
      <section className="register-form-panel">
        <div className="register-card">

          {/* University Logos */}
          <div className="register-university-logos">
            <img
              src={umLogo}
              alt="Universiti Malaya"
              className="register-um-logo"
            />

            <div className="register-logo-divider" />

            <img
              src={fsktmLogo}
              alt="Faculty of Computer Science and Information Technology"
              className="register-fsktm-logo"
            />
          </div>

          <div className="register-welcome-label">
            JOIN THE FOODLOOP COMMUNITY
          </div>

          <h1>Create your account</h1>

          <p className="register-description">
            Join FoodLoop and start making a difference.
          </p>

          <form onSubmit={handleSubmit}>

            {/* Account Type */}
            <fieldset className="register-role-fieldset">
              <legend>Account Type</legend>

              <div className="register-role-options">

                {/* Student Option */}
                <label
                  className={`register-role-option ${role === "student" ? "selected" : ""
                    }`}
                >
                  <input
                    type="radio"
                    name="accountType"
                    value="student"
                    checked={role === "student"}
                    onChange={() => handleRoleChange("student")}
                    disabled={loading}
                  />

                  <svg
                    width="30"
                    height="30"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="1.7"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    aria-hidden="true"
                  >
                    <path d="m2 10 10-5 10 5-10 5-10-5Z" />
                    <path d="M6 12v5c4 3 8 3 12 0v-5" />
                    <path d="M22 10v6" />
                  </svg>

                  <strong>Student</strong>

                  <span>
                    Discover surplus food
                  </span>
                </label>

                {/* Cafeteria Option */}
                <label
                  className={`register-role-option ${role === "cafeteria" ? "selected" : ""
                    }`}
                >
                  <input
                    type="radio"
                    name="accountType"
                    value="cafeteria"
                    checked={role === "cafeteria"}
                    onChange={() => handleRoleChange("cafeteria")}
                    disabled={loading}
                  />

                  <svg
                    width="30"
                    height="30"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="1.7"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    aria-hidden="true"
                  >
                    <path d="M3 9 5 3h14l2 6" />
                    <path d="M3 9v3a3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 6 0V9Z" />
                    <path d="M5 15v6h14v-6" />
                    <path d="M10 21v-6h4v6" />
                  </svg>

                  <strong>Cafeteria</strong>

                  <span>
                    Reduce food waste
                  </span>
                </label>

              </div>
            </fieldset>

            {/* Name */}
            <label htmlFor="name">
              {role === "student"
                ? "Full Name"
                : "Cafeteria Name"}
            </label>

            <input
              id="name"
              type="text"
              placeholder={
                role === "student"
                  ? "Enter your full name"
                  : "Enter cafeteria name"
              }
              value={name}
              onChange={(event) => setName(event.target.value)}
              autoComplete={role === "student" ? "name" : "organization"}
              required
            />

            {/* Email */}
            <label htmlFor="register-email">
              Email Address
            </label>

            <input
              id="register-email"
              type="email"
              placeholder="Enter your email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              autoComplete="email"
              required
            />

            {/* Password */}
            <label htmlFor="register-password">
              Password
            </label>

            <div className="register-password-wrapper">
              <input
                id="register-password"
                type={showPassword ? "text" : "password"}
                placeholder="Create a password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                autoComplete="new-password"
                required
              />

              <button
                type="button"
                className="register-password-toggle"
                aria-label={
                  showPassword
                    ? "Hide password"
                    : "Show password"
                }
                title={
                  showPassword
                    ? "Hide password"
                    : "Show password"
                }
                onClick={() => setShowPassword(!showPassword)}
              >
                <svg
                  width="20"
                  height="20"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.8"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  aria-hidden="true"
                >
                  <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7-10-7-10-7Z" />
                  <circle cx="12" cy="12" r="3" />

                  {showPassword && (
                    <path d="M3 3 21 21" />
                  )}
                </svg>
              </button>
            </div>

            {/* Role-specific Fields */}
            {role === "student" ? (
              <>
                <label htmlFor="matricNo">
                  Matric Number
                </label>

                <input
                  id="matricNo"
                  type="text"
                  placeholder="Enter your matric number"
                  value={matricNo}
                  onChange={(event) => setMatricNo(event.target.value)}
                  required
                />
              </>
            ) : (
              <>
                <label htmlFor="location">
                  Cafeteria Location
                </label>

                <input
                  id="location"
                  type="text"
                  placeholder="Enter cafeteria location"
                  value={location}
                  onChange={(event) => setLocation(event.target.value)}
                  required
                />
              </>
            )}

            {/* Error Message */}
            {error && (
              <p className="register-error" role="alert">
                {error}
              </p>
            )}

            {/* Success Message */}
            {success && (
              <p className="register-success" role="status">
                {success}
              </p>
            )}

            {/* Submit Button */}
            <button
              type="submit"
              className="register-submit-button"
              disabled={loading}
            >
              {loading ? "Creating account..." : "Create account"}

              {!loading && (
                <svg
                  width="20"
                  height="20"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="2"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  aria-hidden="true"
                >
                  <path d="M5 12h14M12 5l7 7-7 7" />
                </svg>
              )}
            </button>

          </form>

          {/* Back to Login */}
          <p className="register-back">
            Already have an account?{" "}

            <button
              type="button"
              onClick={onBackToLogin}
            >
              Sign in
            </button>
          </p>

          {/* Academic Footer */}
          <footer className="register-academic-footer">
            <p>
              Faculty of Computer Science & Information Technology
            </p>

            <p>Universiti Malaya</p>

            <p className="register-project-label">
              Fundamentals of Programming · Student Project 2026
            </p>
          </footer>

        </div>
      </section>
    </main>
  );
}

export default Register;
