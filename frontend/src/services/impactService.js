import { handleInvalidSession } from "./api";

export async function recordWaste(token, record) {
    const response = await fetch("http://localhost:8080/api/waste", {
        method: "POST",
        headers: {
            Authorization: `Bearer ${token}`,
            "Content-Type": "application/json",
        },
        body: JSON.stringify(record),
    });

    const result = await response.json().catch(() => null);

    if (!response.ok) {
        handleInvalidSession(response, result, token);
        throw new Error(result?.error?.message || `Could not save waste (${response.status}).`);
    }

    return result.data;
}
export async function getWasteRecords(token) {
    const response = await fetch("http://localhost:8080/api/waste", {
        headers: { Authorization: `Bearer ${token}` },
    });

    const result = await response.json().catch(() => null);

    if (!response.ok) {
        handleInvalidSession(response, result, token);
        throw new Error(result?.error?.message || `Could not load waste records (${response.status}).`);
    }

    if (!Array.isArray(result?.data)) {
        throw new Error("The server did not return a list of waste records.");
    }

    return result.data;
}
export async function getImpactSummary(token) {
    const response = await fetch("http://localhost:8080/api/impact", {
        headers: { Authorization: `Bearer ${token}` },
    });

    const result = await response.json().catch(() => null);

    if (!response.ok) {
        handleInvalidSession(response, result, token);
        throw new Error(result?.error?.message || `Could not load impact (${response.status}).`);
    }

    const summary = result?.data;
    if (!Number.isFinite(summary?.mealsRescued)
        || !Number.isFinite(summary?.moneySavedCents)) {
        throw new Error("The server did not return valid impact totals.");
    }

    return summary;
}
export async function generateReport(token) {
    const response = await fetch("http://localhost:8080/api/reports", {
        headers: { Authorization: `Bearer ${token}` },
    });

    const result = await response.json().catch(() => null);

    if (!response.ok) {
        handleInvalidSession(response, result, token);
        throw new Error(result?.error?.message || `Could not load report (${response.status}).`);
    }

    if (typeof result?.data !== "string") {
        throw new Error("The server did not return report text.");
    }

    return result.data;
}
export async function getReportAnalytics(token, period = "ALL") {

    const response = await fetch(
        `http://localhost:8080/api/reports/analytics?period=${encodeURIComponent(period)}`,
        {
            headers: {
                Authorization: `Bearer ${token}`
            }
        }
    );

    const result = await response.json().catch(() => null);

    if (!response.ok) {
        handleInvalidSession(response, result, token);

        throw new Error(
            result?.error?.message ||
            "Unable to load analytics report."
        );
    }

    const data = result?.data;

    if (
        !data ||
        !Number.isFinite(data.mealsRescued) ||
        !Number.isFinite(data.moneySavedCents) ||
        !Number.isFinite(data.recordedWasteKg) ||
        !data.reservationStatuses ||
        !Array.isArray(data.dailyTrend) ||
        !Array.isArray(data.wasteByCategory) ||
        !Array.isArray(data.wasteReasons)
    ) {
        throw new Error("Invalid analytics report data.");
    }

    return data;
}
export async function getWasteOverview(
    token,
    query = "",
    category = "ALL"
) {

    const params = new URLSearchParams({
        query,
        category
    });

    const response = await fetch(
        `http://localhost:8080/api/waste/overview?${params}`,
        {
            headers: {
                Authorization: `Bearer ${token}`
            }
        }
    );

    const result = await response.json().catch(() => null);

    if (!response.ok) {

        handleInvalidSession(response, result, token);

        throw new Error(
            result?.error?.message ||
            "Unable to load waste history."
        );
    }

    const data = result?.data;

    if (
        !data ||
        !Number.isFinite(data.totalRecords) ||
        !Number.isFinite(data.totalPortions) ||
        !Number.isFinite(data.totalWasteKg) ||
        !Number.isFinite(data.filteredCount) ||
        !Array.isArray(data.categories) ||
        !Array.isArray(data.records)
    ) {

        throw new Error("Invalid waste overview data.");
    }

    return data;
}