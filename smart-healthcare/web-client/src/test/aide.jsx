import { render } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { vi } from "vitest";
import App from "../App";
import { AuthProvider } from "../auth/AuthContext";

/** Ouvre l'application à une adresse, avec une session déjà connectée (ou non). */
export function ouvrir(chemin, session = null) {
  if (session) {
    sessionStorage.setItem(
      "session",
      JSON.stringify({ identifiant: "test", patientId: null, expireA: Date.now() + 3_600_000, jeton: "jeton-test", ...session }),
    );
  }
  return render(
    <MemoryRouter initialEntries={[chemin]}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  );
}

/** Réponse JSON de fetch */
export const json = (corps, statut = 200) =>
  Promise.resolve(
    new Response(statut === 204 ? null : JSON.stringify(corps), {
      status: statut,
      headers: { "Content-Type": "application/json" },
    }),
  );

/**
 * Remplace fetch par une table « METHODE chemin » → réponse (ou fonction de la requête).
 * Les appels reçus sont notés dans appels.
 */
export function simulerServeur(routes) {
  const appels = [];
  vi.stubGlobal(
    "fetch",
    vi.fn((url, options = {}) => {
      const chemin = new URL(url).pathname + new URL(url).search;
      const cle = `${options.method || "GET"} ${chemin}`;
      appels.push({ cle, url, options, corps: options.body ? safeJson(options.body) : undefined });
      const route = routes[cle];
      if (!route) return json({ detail: `Route non prévue : ${cle}` }, 500);
      // Une même réponse peut servir plusieurs fois : chaque appel reçoit une copie
      return typeof route === "function" ? route(options) : route.then((reponse) => reponse.clone());
    }),
  );
  return appels;
}

function safeJson(texte) {
  try {
    return JSON.parse(texte);
  } catch {
    return texte;
  }
}
