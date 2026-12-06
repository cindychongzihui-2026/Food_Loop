import { useState } from "react";
import { BadgeNavIcon } from "./Navbar";
import {
    getNavigationItems,
    isNavigationActive,
} from "./NavigationItems";

import "./BottomNav.css";

function BottomNav({
    user,
    currentPage,
    onNavigate,
    badges = {},
}) {
    const [moreOpen, setMoreOpen] = useState(false);

    const items = getNavigationItems(user.role);

    function hasBadge(page) {

        if (page === "notifications") {
            return badges.unreadNotificationCount > 0;
        }

        if (page === "reservations") {
            return Boolean(badges.hasOrderUpdates);
        }

        return false;
    }

    const hasMore = items.length > 5;

    const mainItems = hasMore
        ? items.slice(0, 4)
        : items;

    const moreItems = hasMore
        ? items.slice(4)
        : [];

    const moreActive = moreItems.some((item) =>
        isNavigationActive(item.page, currentPage)
    );

    function navigateTo(page) {
        setMoreOpen(false);
        onNavigate(page);
    }

    return (
        <nav
            className="fl-bottom-nav"
            aria-label="Mobile navigation"
            onKeyDown={(event) => {
                if (event.key === "Escape") {
                    setMoreOpen(false);
                }
            }}
        >
            {hasMore && moreOpen && (
                <div
                    className="fl-mobile-more-menu"
                    id="fl-mobile-more-menu"
                >
                    <h3>More features</h3>

                    {moreItems.map((item) => {
                        const active = isNavigationActive(
                            item.page,
                            currentPage
                        );

                        return (
                            <button
                                key={item.page}
                                type="button"
                                className={`fl-more-link ${active ? "active" : ""
                                    }`}
                                aria-current={
                                    active ? "page" : undefined
                                }
                                onClick={() => navigateTo(item.page)}
                            >
                                <BadgeNavIcon
                                    name={item.icon}
                                    showDot={hasBadge(item.page)}
                                />
                                <span>{item.label}</span>
                            </button>
                        );
                    })}
                </div>
            )}

            {mainItems.map((item) => {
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
                        aria-current={
                            active ? "page" : undefined
                        }
                        onClick={() => navigateTo(item.page)}
                    >
                        <span className="fl-bottom-nav-icon">
                            <BadgeNavIcon
                                name={item.icon}
                                size={22}
                                showDot={hasBadge(item.page)}
                            />
                        </span>

                        <span>{item.label}</span>
                    </button>
                );
            })}

            {hasMore && (
                <button
                    type="button"
                    className={`fl-bottom-nav-item ${moreActive || moreOpen ? "active" : ""
                        }`}
                    aria-expanded={moreOpen}
                    aria-controls={
                        moreOpen ? "fl-mobile-more-menu" : undefined
                    }
                    onClick={() => setMoreOpen(!moreOpen)}
                >
                    <span className="fl-bottom-nav-icon">
                        <BadgeNavIcon
                            name="more"
                            size={22}
                            showDot={
                                moreItems.some(item => hasBadge(item.page))
                            }
                        />
                    </span>

                    <span>More</span>
                </button>
            )}
        </nav>
    );
}

export default BottomNav;