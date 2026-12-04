
import { useState } from "react";
import { login } from "../services/api";
import umLogo from "../assets/UMLOGO.webp";
import fsktmLogo from "../assets/FSKTMlogo.webp";
import loginBanner from "../assets/loginbanner.png";
import "./Login.css";

function Login({ onGoToRegister, onLoginSuccess }) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();

    setError("");
    setLoading(true);

    try {
      const data = await login(email, password);
      onLoginSuccess(data.user);
    } catch (err) {
      setError(err.message || "Login failed. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="login-page">
      <div className="login-layout">

        {/* Custom Canva Banner */}
        <section className="login-banner-section">
          <img
            src={loginBanner}
            alt="FoodLoop of Universiti Malaya. Good food, less waste, greener campus."
            className="login-banner-image"
          />
        </section>

        {/* Login Form */}
        <section className="login-form-panel">
          <div className="login-card">

            {/* University Logos */}
            <div className="login-university-logos">
              <img
                src={umLogo}
                alt="Universiti Malaya"
                className="login-um-logo"
              />

              <div className="login-logo-divider" />

              <img
                src={fsktmLogo}
                alt="Faculty of Computer Science and Information Technology"
                className="login-fsktm-logo"
              />
            </div>

            <div className="login-welcome-label">
              WELCOME TO FOODLOOP
            </div>

            <h1>Welcome back!</h1>

            <p className="login-description">
              Sign in to continue your food-saving journey.
            </p>

            <form onSubmit={handleSubmit}>

              {/* Email */}
              <label htmlFor="email">Email address</label>

              <div className="login-input-wrapper">
                <svg
                  className="login-input-icon"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.8"
                  aria-hidden="true"
                >
                  <rect x="3" y="5" width="18" height="14" rx="2" />
                  <path d="m3 7 9 6 9-6" />
                </svg>

                <input
                  id="email"
                  type="email"
                  placeholder="Enter your email"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  autoComplete="email"
                  required
                />
              </div>

              {/* Password */}
              <label htmlFor="password">Password</label>

              <div className="login-input-wrapper login-password-wrapper">
                <svg
                  className="login-input-icon"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.8"
                  aria-hidden="true"
                >
                  <rect x="5" y="10" width="14" height="11" rx="2" />
                  <path d="M8 10V6a4 4 0 0 1 8 0v4" />
                </svg>

                <input
                  id="password"
                  type={showPassword ? "text" : "password"}
                  placeholder="Enter your password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  autoComplete="current-password"
                  required
                />

                <button
                  type="button"
                  className="login-password-toggle"
                  aria-label={showPassword ? "Hide password" : "Show password"}
                  title={showPassword ? "Hide password" : "Show password"}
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

              {/* Error Message */}
              {error && (
                <p className="login-error" role="alert">
                  {error}
                </p>
              )}

              {/* Sign In */}
              <button
                type="submit"
                className="login-submit-button"
                disabled={loading}
              >
                {loading ? "Signing in..." : "Sign in"}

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

            {/* Register */}
            <p className="login-register-link">
              New to FoodLoop?{" "}
              <button
                type="button"
                onClick={onGoToRegister}
              >
                Create account
              </button>
            </p>

            {/* Academic Footer */}
            <footer className="login-academic-footer">
              <p>
                Faculty of Computer Science & Information Technology
              </p>
              <p>Universiti Malaya</p>
              <p className="login-project-label">
                Fundamentals of Programming · Student Project 2026
              </p>
            </footer>

          </div>
        </section>
      </div>
    </main>
  );
}

export default Login;
