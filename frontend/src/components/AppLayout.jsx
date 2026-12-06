import { useEffect, useState } from "react";

import Navbar from "./Navbar";
import BottomNav from "./BottomNav";

import {
    getNavigationBadges,
    getToken
} from "../services/api";

import "./AppLayout.css";

function AppLayout({
    user,
    currentPage,
    onNavigate,
    onLogout,
    children,
}) {

    const [badges, setBadges] = useState({
        unreadNotificationCount: 0,
        hasOrderUpdates: false
    });

    useEffect(() => {
        window.scrollTo(0, 0);
    }, [currentPage]);

    useEffect(() => {

        let cancelled = false;
        let fetching = false;

        const token = getToken();

        setBadges({
            unreadNotificationCount: 0,
            hasOrderUpdates: false
        });

        if (
            user.role !== "STUDENT" &&
            user.role !== "CAFETERIA"
        ) {
            return;
        }

        async function refreshBadges() {

            if (fetching || cancelled) return;

            fetching = true;

            try {

                const data = await getNavigationBadges();

                if (!cancelled && getToken() === token) {
                    setBadges(data);
                }

            } catch (error) {

                console.warn(
                    "Unable to refresh navigation badges:",
                    error.message
                );

            } finally {
                fetching = false;
            }
        }

        refreshBadges();

        const timer = setInterval(
            refreshBadges,
            10000
        );

        window.addEventListener(
            "foodloop:badges-refresh",
            refreshBadges
        );

        window.addEventListener(
            "focus",
            refreshBadges
        );

        return () => {

            cancelled = true;

            clearInterval(timer);

            window.removeEventListener(
                "foodloop:badges-refresh",
                refreshBadges
            );

            window.removeEventListener(
                "focus",
                refreshBadges
            );
        };

    }, [user.userId, user.role, currentPage]);

    return (
        <div className="fl-app-layout">

            <Navbar
                user={user}
                currentPage={currentPage}
                onNavigate={onNavigate}
                onLogout={onLogout}
                badges={badges}
            />

            <div className="fl-app-content">
                {children}
            </div>

            <BottomNav
                user={user}
                currentPage={currentPage}
                onNavigate={onNavigate}
                badges={badges}
            />

        </div>
    );
}

export default AppLayout;