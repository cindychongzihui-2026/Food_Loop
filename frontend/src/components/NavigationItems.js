
export function getNavigationItems(role) {
    if (role === "STUDENT") {
        return [
            { page: "dashboard", label: "Home", icon: "home" },
            { page: "reservations", label: "Orders", icon: "orders" },
            { page: "notifications", label: "Notifications", icon: "bell" },
            { page: "profile", label: "Me", icon: "user" },
        ];
    }

    if (role === "CAFETERIA") {
        return [
            { page: "dashboard", label: "Dashboard", icon: "home" },
            { page: "reservations", label: "Reservations", icon: "orders" },
            { page: "notifications", label: "Notifications", icon: "bell" },
            { page: "profile", label: "Profile", icon: "user" },
        ];
    }

    if (role === "ADMIN") {
        return [
            { page: "dashboard", label: "Dashboard", icon: "home" },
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
