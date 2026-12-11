export const API_URL = (import.meta.env.VITE_API_URL || "http://localhost:8080").replace(/\/$/, "");

export const WS_URL = API_URL.replace(/^http/, "ws") + "/graphql";
