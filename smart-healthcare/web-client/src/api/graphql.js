import { ApiError, appeler } from "./http";

/**
 * Une requête GraphQL (POST /graphql). Les erreurs partielles (un service arrêté, un champ
 * refusé au rôle) n'empêchent pas d'afficher le reste : elles sont renvoyées à part.
 * @returns {Promise<{data: object, erreurs: string[]}>}
 */
export async function executer(jeton, query, variables = {}) {
  const corps = await appeler("/graphql", { jeton, methode: "POST", corps: { query, variables } });
  const erreurs = (corps.errors || []).map((e) => e.message);
  if (!corps.data) throw new ApiError(200, erreurs.join(" ; ") || "Réponse GraphQL vide");
  return { data: corps.data, erreurs };
}

const CONSTANTE = "frequenceCardiaque spo2 frequenceRespiratoire chute horodatage";

/**
 * Fiche d'un patient en une seule requête. Chaque rôle ne demande que les champs qu'il a le
 * droit de lire (conception, section 10) : un champ refusé annulerait toute la fiche.
 */
export function requeteFiche(role) {
  const commun = `
    id serviceHospitalier pathologie niveauRisque nom prenom
    dernieresConstantes { ${CONSTANTE} }
    alertesRecentes(limite: 5) { id gravite motif mesure { ${CONSTANTE} } }`;
  const medecin = `
    dateNaissance groupeSanguin allergies antecedents
    telephone adresse ville contactUrgence
    traitementEnCours { id medicament posologie dateFin }
    historiqueSoins(limite: 10) { code libelle date }`;
  return `query Fiche($id: ID!) { patient(id: $id) { ${commun} ${role === "MEDECIN" ? medecin : ""} } }`;
}

export const lirePatient = (jeton, role, id) => executer(jeton, requeteFiche(role), { id });

export const listerPatients = (jeton, filtre) =>
  executer(
    jeton,
    `query Patients($filtre: FiltrePatient) {
      patients(filtre: $filtre) { id nom prenom serviceHospitalier pathologie niveauRisque }
    }`,
    { filtre },
  );

const INTERVENTION = `id alerteId statut gravite type couverture referenceExterne patient { id nom prenom }`;
export const INTERVENTION_ABONNEMENT = `subscription { interventionMiseAJour { ${INTERVENTION} } }`;
export const ALERTE_ABONNEMENT = `subscription { alerteRecue { id patientId gravite motif mesure { ${CONSTANTE} } } }`;
export const CONSTANTES_ABONNEMENT = `subscription Suivi($patientId: ID!) { constantes(patientId: $patientId) { ${CONSTANTE} } }`;

export const listerInterventions = (jeton, statut) =>
  executer(
    jeton,
    `query Interventions($statut: StatutIntervention) { interventions(statut: $statut) { ${INTERVENTION} } }`,
    { statut: statut || null },
  );

export const cloturerIntervention = (jeton, id) =>
  executer(jeton, `mutation Cloturer($id: ID!) { cloturerIntervention(id: $id) { ${INTERVENTION} } }`, { id });
