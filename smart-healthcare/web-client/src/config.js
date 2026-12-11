// Adresse de la Gateway, seul point d'accès du client (aucun appel direct à un service)
export const API_URL = (import.meta.env.VITE_API_URL || "http://localhost:8080").replace(/\/$/, "");

// Le WebSocket des abonnements GraphQL passe aussi par la Gateway
export const WS_URL = API_URL.replace(/^http/, "ws") + "/graphql";
