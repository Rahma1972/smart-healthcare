import { createClient } from "graphql-ws";
import { WS_URL } from "../config";

// Un seul WebSocket par session : le jeton part dans le premier message (connection_init),
// car un navigateur ne peut pas ajouter d'en-tête à l'ouverture d'un WebSocket.
let client = null;
let jetonDuClient = null;

function obtenirClient(jeton) {
  if (client && jetonDuClient !== jeton) fermerAbonnements();
  if (!client) {
    jetonDuClient = jeton;
    client = createClient({
      url: WS_URL,
      lazy: true,
      connectionParams: () => ({ Authorization: `Bearer ${jeton}` }),
      retryAttempts: 5,
      // Jeton refusé (4401, 4403) ou requête invalide (4400) : réessayer ne servirait à rien
      shouldRetry: (evenement) => ![4400, 4401, 4403].includes(evenement?.code),
    });
  }
  return client;
}

export function fermerAbonnements() {
  if (client) client.dispose();
  client = null;
  jetonDuClient = null;
}

/**
 * Souscrit à un abonnement GraphQL.
 * @returns {() => void} fonction qui annule l'abonnement
 */
export function abonner(jeton, query, variables, { surMessage, surErreur, surConnexion }) {
  const connexion = obtenirClient(jeton);
  const retirerConnecte = connexion.on("connected", () => surConnexion?.(true));
  const retirerFerme = connexion.on("closed", () => surConnexion?.(false));
  const annuler = connexion.subscribe(
    { query, variables },
    {
      next: (resultat) => {
        if (resultat.errors?.length) surErreur?.(resultat.errors.map((e) => e.message).join(" ; "));
        if (resultat.data) surMessage(resultat.data);
      },
      error: (erreur) => {
        const brut = Array.isArray(erreur) ? erreur.map((e) => e.message).join(" ; ") : null;
        surErreur?.(brut || "Connexion temps réel interrompue ou refusée.");
      },
      complete: () => {},
    },
  );
  return () => {
    annuler();
    retirerConnecte();
    retirerFerme();
  };
}
