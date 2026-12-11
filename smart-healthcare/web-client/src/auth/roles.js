// Une seule table décrit les écrans : elle sert au menu et au contrôle d'accès des routes.
export const ECRANS = [
  { chemin: "/rendez-vous", libelle: "Rendez-vous", roles: ["PATIENT"] },
  { chemin: "/ordonnances", libelle: "Ordonnances", roles: ["PATIENT"] },
  { chemin: "/profil", libelle: "Mon profil", roles: ["PATIENT"] },
  { chemin: "/interventions", libelle: "Interventions", roles: ["MEDECIN", "INFIRMIER"] },
  { chemin: "/alertes", libelle: "Alertes en direct", roles: ["MEDECIN", "INFIRMIER"] },
  { chemin: "/patients", libelle: "Patients", roles: ["MEDECIN", "ADMINISTRATEUR"] },
  // Fiche d'un patient : ouverte depuis une liste, sans entrée de menu
  { chemin: "/patients/:id", roles: ["MEDECIN", "INFIRMIER"], horsMenu: true },
  { chemin: "/processus", libelle: "Processus", roles: ["MEDECIN", "ADMINISTRATEUR"] },
  { chemin: "/creneaux", libelle: "Créneaux", roles: ["ADMINISTRATEUR"] },
  { chemin: "/droits", libelle: "Droits et garanties", roles: ["ADMINISTRATEUR"] },
];

export const LIBELLES_ROLES = {
  PATIENT: "Patient",
  MEDECIN: "Médecin",
  INFIRMIER: "Infirmier",
  ADMINISTRATEUR: "Administrateur",
  SERVICE: "Compte technique",
};

export const ecransDuRole = (role) => ECRANS.filter((e) => e.roles.includes(role) && !e.horsMenu);

/** Page d'accueil de chaque rôle */
export function accueil(role) {
  return ecransDuRole(role)[0]?.chemin ?? "/connexion";
}
