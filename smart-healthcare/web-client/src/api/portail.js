import { appeler } from "./http";

const BASE = "/api/portal";

export const listerMedecins = (jeton) => appeler(`${BASE}/medecins`, { jeton }).then((r) => r.elements);

export function listerCreneaux(jeton, { medecinId, date } = {}) {
  const parametres = new URLSearchParams();
  if (medecinId) parametres.set("medecinId", medecinId);
  if (date) parametres.set("date", date);
  const requete = parametres.toString();
  return appeler(`${BASE}/creneaux${requete ? "?" + requete : ""}`, { jeton }).then((r) => r.elements);
}

export const ouvrirCreneau = (jeton, creneau) =>
  appeler(`${BASE}/creneaux`, { jeton, methode: "POST", corps: creneau });

export const lireProfil = (jeton, patientId) => appeler(`${BASE}/patients/${patientId}`, { jeton });

export const modifierProfil = (jeton, patientId, modifications) =>
  appeler(`${BASE}/patients/${patientId}`, { jeton, methode: "PATCH", corps: modifications });

export const listerOrdonnances = (jeton, patientId) =>
  appeler(`${BASE}/patients/${patientId}/ordonnances`, { jeton }).then((r) => r.elements);

export const listerRendezVous = (jeton, patientId) =>
  appeler(`${BASE}/rendez-vous?patientId=${encodeURIComponent(patientId)}`, { jeton }).then(
    (r) => r.elements,
  );

export const reserver = (jeton, patientId, creneauId, motif) =>
  appeler(`${BASE}/rendez-vous`, {
    jeton,
    methode: "POST",
    corps: { patientId, creneauId, ...(motif ? { motif } : {}) },
  });

export const deplacer = (jeton, id, creneauId, motif) =>
  appeler(`${BASE}/rendez-vous/${id}`, {
    jeton,
    methode: "PUT",
    corps: { creneauId, ...(motif ? { motif } : {}) },
  });

export const annuler = (jeton, id) => appeler(`${BASE}/rendez-vous/${id}`, { jeton, methode: "DELETE" });

export const lireAmbulance = (jeton, id) => appeler(`${BASE}/ambulances/${id}`, { jeton });
