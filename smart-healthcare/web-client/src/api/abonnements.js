import { createClient } from "graphql-ws";
import { WS_URL } from "../config";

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
