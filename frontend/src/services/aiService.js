import { handleInvalidSession } from "./api";

export async function generateRecommendations(token) {
    const response = await fetch("http://localhost:8080/api/ai/advice", {
        method: "POST",
        headers: { Authorization: `Bearer ${token}` },
    });

    const result = await response.json().catch(() => null);

    if (!response.ok) {
        handleInvalidSession(response, result, token);
        throw new Error(result?.error?.message || `AI request failed (${response.status}).`);
    }

    if (typeof result?.data !== "string") {
        throw new Error("The server did not return an AI recommendation.");
    }

    return result.data;
}