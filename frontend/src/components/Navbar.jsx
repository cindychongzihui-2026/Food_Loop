
import {
    getNavigationItems,
    isNavigationActive,
} from "./NavigationItems";

import "./Navbar.css";
import FoodLoopLogo from "../assets/foodloop-logo.png";

export function NavIcon({ name, size = 22 }) {
    return (
        <svg
            width={size}
            height={size}
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.8"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
        >
            {name === "home" && (
                <>
                    <path d="m3 10 9-7 9 7v11H3Z" />
                    <path d="M9 21v-8h6v8" />
                </>
            )}

            {name === "orders" && (
                <>
                    <rect x="5" y="4" width="14" height="17" rx="2" />
                    <path d="M9 9h6M9 13h6M9 17h4" />
                </>
            )}

            {name === "bell" && (
                <>
                    <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
                    <path d="M10 21h4" />
                </>
            )}

            {name === "user" && (
                <>
                    <circle cx="12" cy="8" r="4" />
                    <path d="M4 21v-2a8 8 0 0 1 16 0v2" />
                </>
            )}

            {name === "logout" && (
                <>
                    <path d="M10 4H4v16h6" />
                    <path d="M9 12h12m-5-5 5 5-5 5" />
                </>
            )}

            {name === "leaf" && (
                <>
                    <path d="M20 4C8 3 3 9 5 15c2 7 15 7 15-11Z" />
                    <path d="M4 21 15 10" />
                </>
            )}

            {name === "explore" && (
                <>
                    <circle cx="12" cy="12" r="9" />
                    <path d="m16 8-3 5-5 3 3-5Z" />
                </>
            )}
            {name === "impact" && (
                <>
                    <path d="M20 4C8 3 3 9 5 15c2 7 15 7 15-11Z" />
                    <path d="M4 21 15 10" />
                </>
            )}

            {name === "waste" && (
                <>
                    <path d="M3 6h18M9 6V3h6v3" />
                    <path d="m5 6 1 15h12l1-15" />
                    <path d="M10 10v7M14 10v7" />
                </>
            )}

            {name === "history" && (
                <>
                    <path d="M3 12a9 9 0 1 0 3-7" />
                    <path d="M3 4v7h7" />
                    <path d="M12 7v5l3 2" />
                </>
            )}

            {name === "report" && (
                <>
                    <path d="M5 3h10l4 4v14H5Z" />
                    <path d="M14 3v5h5M8 12h8M8 16h8" />
                </>
            )}

            {name === "ai" && (
                <>
                    <path d="m12 3 2.5 6.5L21 12l-6.5 2.5L12 21l-2.5-6.5L3 12l6.5-2.5Z" />
                    <path d="M19 2v4M17 4h4" />
                </>
            )}

            {name === "more" && (
                <>
                    <circle cx="5" cy="12" r="1" />
                    <circle cx="12" cy="12" r="1" />
                    <circle cx="19" cy="12" r="1" />
                </>
            )}
        </svg>
    );
}

export function BadgeNavIcon({
    name,
    size = 22,
    showDot = false
}) {
    return (
        <span className="fl-badge-icon">

            <NavIcon name={name} size={size} />

            {showDot && (
                <span
                    className="fl-nav-red-dot"
                    aria-label="New updates"
                />
            )}

        </span>
    );
}

function Navbar({
    user,
    currentPage,
    onNavigate,
    onLogout,
    badges = {},
}) {
    const items = getNavigationItems(user.role);

    return (
        <header className="fl-navbar">
            <div className="fl-navbar-inner">

                {/* Brand */}
                <button
                    type="button"
                    className="fl-nav-brand"
                    onClick={() => onNavigate("dashboard")}
                    aria-label="FoodLoop home"
                >
                    <img
                        src={FoodLoopLogo}
                        alt="FoodLoop Logo"
                        className="fl-brand-logo"
                    />
                </button>

                {/* Desktop Navigation */}
                <nav
                    className="fl-desktop-navigation"
                    aria-label="Main navigation"
                >
                    {items.map((item) => {
                        const active = isNavigationActive(
                            item.page,
                            currentPage
                        );

                        return (
                            <button
                                key={item.page}
                                type="button"
                                className={`fl-nav-link ${active ? "active" : ""
                                    }`}
                                aria-current={active ? "page" : undefined}
                                onClick={() => onNavigate(item.page)}
                            >
                                <BadgeNavIcon
                                    name={item.icon}
                                    size={19}
                                    showDot={
                                        (item.page === "notifications" &&
                                            badges.unreadNotificationCount > 0)
                                        ||
                                        (item.page === "reservations" &&
                                            badges.hasOrderUpdates)
                                    }
                                />
                                <span>{item.label}</span>
                            </button>
                        );
                    })}
                </nav>

                {/* Account Area */}
                <div className="fl-nav-account">

                    <button
                        type="button"
                        className="fl-nav-profile"
                        onClick={() => onNavigate("profile")}
                        aria-label="Open profile"
                    >
                        <span className="fl-nav-avatar">
                            {(user.name || "U").charAt(0).toUpperCase()}
                        </span>

                        <span className="fl-nav-user-details">
                            <strong>{user.name || "User"}</strong>
                            <small>{user.role}</small>
                        </span>
                    </button>

                    <button
                        type="button"
                        className="fl-nav-logout"
                        onClick={onLogout}
                        aria-label="Logout"
                        title="Logout"
                    >
                        <NavIcon name="logout" size={21} />
                    </button>

                </div>
            </div>
        </header>
    );
}

export default Navbar;
