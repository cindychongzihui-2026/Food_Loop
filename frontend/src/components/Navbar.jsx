
import {
    getNavigationItems,
    isNavigationActive,
} from "./NavigationItems";

import "./Navbar.css";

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
        </svg>
    );
}

function Navbar({
    user,
    currentPage,
    onNavigate,
    onLogout,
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
                    <span className="fl-nav-brand-icon">
                        <NavIcon name="leaf" size={25} />
                    </span>

                    <span className="fl-nav-brand-text">
                        <strong>FoodLoop</strong>
                        <small>Universiti Malaya</small>
                    </span>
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
                                <NavIcon name={item.icon} size={19} />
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
