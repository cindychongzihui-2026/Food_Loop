
import { NavIcon } from "./Navbar";

import {
    getNavigationItems,
    isNavigationActive,
} from "./NavigationItems";

import "./BottomNav.css";

function BottomNav({
    user,
    currentPage,
    onNavigate,
}) {
    const items = getNavigationItems(user.role);

    return (
        <nav
            className="fl-bottom-nav"
            aria-label="Mobile navigation"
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
                        className={`fl-bottom-nav-item ${active ? "active" : ""
                            }`}
                        aria-current={active ? "page" : undefined}
                        onClick={() => onNavigate(item.page)}
                    >
                        <span className="fl-bottom-nav-icon">
                            <NavIcon name={item.icon} size={22} />
                        </span>

                        <span>{item.label}</span>
                    </button>
                );
            })}
        </nav>
    );
}

export default BottomNav;
