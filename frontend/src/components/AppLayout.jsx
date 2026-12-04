
import { useEffect } from "react";
import Navbar from "./Navbar";
import BottomNav from "./BottomNav";
import "./AppLayout.css";

function AppLayout({
    user,
    currentPage,
    onNavigate,
    onLogout,
    children,
}) {
    useEffect(() => {
        window.scrollTo(0, 0);
    }, [currentPage]);

    return (
        <div className="fl-app-layout">

            <Navbar
                user={user}
                currentPage={currentPage}
                onNavigate={onNavigate}
                onLogout={onLogout}
            />

            <div className="fl-app-content">
                {children}
            </div>

            <BottomNav
                user={user}
                currentPage={currentPage}
                onNavigate={onNavigate}
            />

        </div>
    );
}

export default AppLayout;
