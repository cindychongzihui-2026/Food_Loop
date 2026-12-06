export function getNavigationItems(role) {
    if (role === "STUDENT") {
        return [
            { page: "dashboard", label: "Overview", icon: "home" },
            { page: "explore-food", label: "Explore Food", icon: "explore" },
            { page: "reservations", label: "My Orders", icon: "orders" },
            { page: "notifications", label: "Notifications", icon: "bell" },
            { page: "impact-dashboard", label: "My Impact", icon: "impact" },
            { page: "profile", label: "Profile", icon: "user" },
        ];
    }

    if (role === "CAFETERIA") {
        return [
            { page: "dashboard", label: "Overview", icon: "home" },
            { page: "food-management", label: "Food Management", icon: "explore" },
            { page: "reservations", label: "Reservations", icon: "orders" },
            { page: "notifications", label: "Notifications", icon: "bell" },
            { page: "impact-dashboard", label: "Impact", icon: "impact" },
            { page: "waste-add", label: "Record Waste", icon: "waste" },
            { page: "waste-history", label: "Waste History", icon: "history" },
            { page: "sustainability-report", label: "Reports", icon: "report" },
            { page: "ai-advisor", label: "AI Advisor", icon: "ai" },
            { page: "profile", label: "Profile", icon: "user" },
        ];
    }

    if (role === "ADMIN") {
        return [
            { page: "dashboard", label: "Overview", icon: "home" },
            { page: "impact-dashboard", label: "System Impact", icon: "impact" },
            { page: "sustainability-report", label: "Reports", icon: "report" },
            { page: "profile", label: "Profile", icon: "user" },
        ];
    }

    return [];
}

export function isNavigationActive(page, currentPage) {
    if (page === "profile" && currentPage === "changePassword") {
        return true;
    }

    return page === currentPage;
}