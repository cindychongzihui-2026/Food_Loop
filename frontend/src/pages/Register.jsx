
import { useState } from "react";
import { register } from "../services/api";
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
    } catch (err) {
      setError(err.message || "Registration failed. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="register-page">
      <section className="register-card">
        <div className="register-logo">FoodLoop</div>

        <p className="register-tagline">
          Save Food. Save Money. Save the Planet.
        </p>

        <h1>Create Account</h1>
        <p className="register-description">
          Join FoodLoop and start making a difference.
        </p>

        <form onSubmit={handleSubmit}>
          <label htmlFor="role">Account Type</label>
          <select
            id="role"
            value={role}
            onChange={(event) => {
              setRole(event.target.value);
              setName("");
              setError("");
              setSuccess("");
            }}
          >
            <option value="student">Student</option>
            <option value="cafeteria">Cafeteria</option>
          </select>

          <label htmlFor="name">
            {role === "student" ? "Full Name" : "Cafeteria Name"}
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
            required
          />

          <label htmlFor="register-email">Email Address</label>
          <input
            id="register-email"
            type="email"
            placeholder="Enter your email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            required
          />

          <label htmlFor="register-password">Password</label>

          <div className="password-input-wrapper">
            <input
              id="register-password"
              type={showPassword ? "text" : "password"}
              placeholder="Create a password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              required
            />

            
          <button
            type="button"
            className="password-toggle"
            aria-label={showPassword ? "Hide password" : "Show password"}
            title={showPassword ? "Hide password" : "Show password"}
            onClick={() => setShowPassword(!showPassword)}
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
              {showPassword ? (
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

          </div>

          {role === "student" ? (
            <>
              <label htmlFor="matricNo">Matric Number</label>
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
              <label htmlFor="location">Cafeteria Location</label>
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

          {error && <p className="register-error">{error}</p>}
          {success && <p className="register-success">{success}</p>}

          <button type="submit" disabled={loading}>
            {loading ? "Creating Account..." : "Register"}
          </button>
        </form>

        <p className="register-back">
          Already have an account?{" "}
          <span onClick={onBackToLogin}>Login here</span>
        </p>
      </section>
    </main>
  );
}

export default Register;
