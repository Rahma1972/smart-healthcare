import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { json, ouvrir, simulerServeur } from "./aide";

// Aucun vrai WebSocket dans les tests : les abonnements sont simulés
const abonner = vi.fn(() => () => {});
vi.mock("../api/abonnements", () => ({
  abonner: (...args) => abonner(...args),
  fermerAbonnements: vi.fn(),
}));

beforeEach(() => abonner.mockClear());
afterEach(() => vi.unstubAllGlobals());

describe("connexion et accès par rôle", () => {
  it("connecte un médecin et ouvre son écran d'accueil", async () => {
    const appels = simulerServeur({
      "POST /api/auth/login": json({ jeton: "jwt", type: "Bearer", expireDans: 3600, role: "MEDECIN" }),
      "POST /graphql": json({ data: { interventions: [] } }),
    });
    const u = userEvent.setup();
    ouvrir("/connexion");
    await u.type(screen.getByLabelText("Identifiant"), "medecin");
    await u.type(screen.getByLabelText("Mot de passe"), "medecin-demo");
    await u.click(screen.getByRole("button", { name: "Se connecter" }));
    expect(await screen.findByRole("heading", { name: "Interventions" })).toBeInTheDocument();
    expect(appels[0].corps).toEqual({ identifiant: "medecin", motDePasse: "medecin-demo" });
    expect(JSON.parse(sessionStorage.getItem("session")).role).toBe("MEDECIN");
  });

  it("n'affiche aucun compte ni mot de passe sur la page de connexion", () => {
    ouvrir("/connexion");
    expect(screen.queryByText(/démonstration/i)).toBeNull();
    expect(screen.queryByRole("button", { name: "Médecin" })).toBeNull();
  });

  it("affiche l'erreur d'un mauvais mot de passe", async () => {
    simulerServeur({ "POST /api/auth/login": json({ detail: "Identifiants invalides" }, 401) });
    const u = userEvent.setup();
    ouvrir("/connexion");
    await u.type(screen.getByLabelText("Identifiant"), "patient");
    await u.type(screen.getByLabelText("Mot de passe"), "faux");
    await u.click(screen.getByRole("button", { name: "Se connecter" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Identifiant ou mot de passe incorrect.");
  });

  it("renvoie un visiteur non connecté vers la connexion", () => {
    ouvrir("/patients");
    expect(screen.getByRole("heading", { name: "Smart Healthcare" })).toBeInTheDocument();
  });

  it("un patient n'accède pas à l'écran des patients et ne voit que son menu", async () => {
    simulerServeur({ "GET /api/portal/patients/PAT-0001/ordonnances": json({ total: 0, elements: [] }) });
    ouvrir("/patients", { role: "PATIENT", patientId: "PAT-0001" });
    const menu = screen.getByRole("navigation", { name: "Navigation principale" });
    expect(within(menu).getByText("Rendez-vous")).toBeInTheDocument();
    expect(within(menu).queryByText("Patients")).not.toBeInTheDocument();
    expect(within(menu).queryByText("Processus")).not.toBeInTheDocument();
  });

  it("ignore une session expirée", () => {
    sessionStorage.setItem("session", JSON.stringify({ jeton: "x", role: "ADMINISTRATEUR", expireA: Date.now() - 1000 }));
    ouvrir("/droits");
    expect(screen.getByRole("heading", { name: "Smart Healthcare" })).toBeInTheDocument();
  });

  it("se déconnecte et efface le jeton", async () => {
    simulerServeur({ "GET /api/orchestration/processus": json([]) });
    const u = userEvent.setup();
    ouvrir("/processus", { role: "ADMINISTRATEUR" });
    await u.click(await screen.findByRole("button", { name: "Se déconnecter" }));
    expect(sessionStorage.getItem("session")).toBeNull();
    expect(screen.getByLabelText("Identifiant")).toBeInTheDocument();
  });
});

describe("parcours patient", () => {
  const creneau = { id: 7, medecinId: "MED-0001", debut: "2026-12-10T09:00:00", dureeMinutes: 30, disponible: true };

  it("réserve un créneau avec le motif saisi", async () => {
    let reserves = false;
    const appels = simulerServeur({
      "GET /api/portal/rendez-vous?patientId=PAT-0001": () =>
        json({ total: 0, elements: [] }),
      "GET /api/portal/medecins": json({ total: 1, elements: [{ id: "MED-0001", nom: "Dr Demo-Un", specialite: "Cardiologie" }] }),
      "GET /api/portal/creneaux": () => json({ total: 1, elements: reserves ? [] : [creneau] }),
      "POST /api/portal/rendez-vous": () => {
        reserves = true;
        return json({ id: 1, patientId: "PAT-0001", creneauId: 7 }, 201);
      },
    });
    const u = userEvent.setup();
    ouvrir("/rendez-vous", { role: "PATIENT", patientId: "PAT-0001" });
    const choix = await screen.findByLabelText("Créneau disponible");
    await waitFor(() => expect(within(choix).getAllByRole("option")).toHaveLength(2));
    await u.selectOptions(choix, "7");
    await u.type(screen.getByLabelText("Motif (facultatif)"), "Contrôle");
    await u.click(screen.getByRole("button", { name: "Réserver" }));
    expect(await screen.findByText("Rendez-vous réservé.")).toBeInTheDocument();
    const envoi = appels.find((a) => a.cle === "POST /api/portal/rendez-vous");
    expect(envoi.corps).toEqual({ patientId: "PAT-0001", creneauId: 7, motif: "Contrôle" });
    expect(envoi.options.headers.Authorization).toBe("Bearer jeton-test");
  });

  it("montre le refus du service quand le créneau est déjà pris", async () => {
    simulerServeur({
      "GET /api/portal/rendez-vous?patientId=PAT-0001": json({ total: 0, elements: [] }),
      "GET /api/portal/medecins": json({ total: 0, elements: [] }),
      "GET /api/portal/creneaux": json({ total: 1, elements: [creneau] }),
      "POST /api/portal/rendez-vous": json({ detail: "Ce créneau n'est plus disponible" }, 409),
    });
    const u = userEvent.setup();
    ouvrir("/rendez-vous", { role: "PATIENT", patientId: "PAT-0001" });
    const choix = await screen.findByLabelText("Créneau disponible");
    await waitFor(() => expect(within(choix).getAllByRole("option")).toHaveLength(2));
    await u.selectOptions(choix, "7");
    await u.click(screen.getByRole("button", { name: "Réserver" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Ce créneau n'est plus disponible");
  });

  it("n'envoie que les champs modifiés du profil", async () => {
    const profil = { id: "PAT-0001", nom: "Demo-A", prenom: "Amine", telephone: "+216 20 000 001", email: "a@demo.tn", adresse: "1 rue X", ville: "Ariana", contactUrgence: "Proche" };
    const appels = simulerServeur({
      "GET /api/portal/patients/PAT-0001": json(profil),
      "PATCH /api/portal/patients/PAT-0001": json({ ...profil, ville: "Tunis" }),
    });
    const u = userEvent.setup();
    ouvrir("/profil", { role: "PATIENT", patientId: "PAT-0001" });
    const ville = await screen.findByLabelText("Ville");
    await waitFor(() => expect(ville).toHaveValue("Ariana"));
    await u.clear(ville);
    await u.type(ville, "Tunis");
    await u.click(screen.getByRole("button", { name: "Enregistrer" }));
    expect(await screen.findByText("Coordonnées mises à jour.")).toBeInTheDocument();
    expect(appels.find((a) => a.cle.startsWith("PATCH")).corps).toEqual({ ville: "Tunis" });
  });
});

describe("parcours soignant et administrateur", () => {
  const fiche = {
    data: {
      patient: {
        id: "PAT-0001", serviceHospitalier: "Cardiologie", pathologie: "Hypertension", niveauRisque: "ELEVE",
        nom: "Demo-A", prenom: "Amine",
        dernieresConstantes: { frequenceCardiaque: 150, spo2: 96, frequenceRespiratoire: 16, chute: false, horodatage: "2026-12-01T20:46:00Z" },
        alertesRecentes: [{ id: "a1", gravite: "CRITIQUE", motif: "Anomalie cardiaque : 150 bpm", mesure: null }],
      },
    },
  };

  it("l'infirmier ne demande pas l'historique et ne voit pas le dossier certifié", async () => {
    const appels = simulerServeur({ "POST /graphql": json(fiche) });
    ouvrir("/patients/PAT-0001", { role: "INFIRMIER" });
    expect(await screen.findByText("Anomalie cardiaque : 150 bpm")).toBeInTheDocument();
    expect(appels[0].corps.query).not.toContain("historiqueSoins");
    expect(appels[0].corps.variables).toEqual({ id: "PAT-0001" });
    expect(screen.queryByText("Dossier certifié")).not.toBeInTheDocument();
  });

  it("le médecin voit le dossier complet et un service arrêté n'efface pas la fiche", async () => {
    const complete = structuredClone(fiche);
    Object.assign(complete.data.patient, {
      dateNaissance: "1985-03-12", groupeSanguin: "A+", allergies: ["Pénicilline"], antecedents: [],
      telephone: null, adresse: null, ville: null, contactUrgence: null, traitementEnCours: null, historiqueSoins: [{ code: "ECG", libelle: "Électrocardiogramme", date: "2026-09-15" }],
    });
    complete.errors = [{ message: "Service portail indisponible" }];
    const appels = simulerServeur({ "POST /graphql": json(complete) });
    ouvrir("/patients/PAT-0001", { role: "MEDECIN" });
    expect(await screen.findByText("Dossier certifié")).toBeInTheDocument();
    expect(appels[0].corps.query).toContain("historiqueSoins");
    expect(screen.getByText(/Pénicilline/)).toBeInTheDocument();
    expect(screen.getByRole("status", { name: "" })).toBeDefined();
    expect(screen.getByText(/Service portail indisponible/)).toBeInTheDocument();
  });

  it("filtre les patients par niveau de risque", async () => {
    const appels = simulerServeur({
      "POST /graphql": json({ data: { patients: [{ id: "PAT-0001", nom: "Demo-A", prenom: "Amine", serviceHospitalier: "Cardiologie", pathologie: "Hypertension", niveauRisque: "ELEVE" }] } }),
    });
    const u = userEvent.setup();
    ouvrir("/patients", { role: "MEDECIN" });
    await screen.findByText("Amine Demo-A");
    await u.selectOptions(screen.getByLabelText("Niveau de risque"), "ELEVE");
    await u.click(screen.getByRole("button", { name: "Filtrer" }));
    await waitFor(() => expect(appels.at(-1).corps.variables).toEqual({ filtre: { niveauRisque: "ELEVE" } }));
  });

  it("l'administrateur voit les noms sans lien vers la fiche", async () => {
    simulerServeur({
      "POST /graphql": json({ data: { patients: [{ id: "PAT-0002", nom: "Demo-B", prenom: "Salma", serviceHospitalier: "Pneumologie", pathologie: "Asthme", niveauRisque: "MODERE" }] } }),
    });
    ouvrir("/patients", { role: "ADMINISTRATEUR" });
    expect(await screen.findByText("Salma Demo-B")).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: /Salma/ })).not.toBeInTheDocument();
  });

  it("clôture une fiche (médecin) et abonne la page aux mises à jour", async () => {
    const ouverte = { id: "F1", alerteId: "A1", statut: "OUVERTE", gravite: "CRITIQUE", type: "AMBULANCE", couverture: "VALIDEE", referenceExterne: "1", patient: { id: "PAT-0001", nom: "Demo-A", prenom: "Amine" } };
    const appels = simulerServeur({
      "POST /graphql": (options) =>
        JSON.parse(options.body).query.includes("mutation")
          ? json({ data: { cloturerIntervention: { ...ouverte, statut: "CLOTUREE" } } })
          : json({ data: { interventions: [ouverte] } }),
      "GET /api/portal/ambulances/1": json({ id: 1, statut: "DEMANDEE", adresse: "1 rue X", motif: "Cardiaque" }),
    });
    const u = userEvent.setup();
    ouvrir("/interventions", { role: "MEDECIN" });
    await screen.findByText("Ambulance");
    expect(abonner).toHaveBeenCalled();
    expect(abonner.mock.calls[0][1]).toContain("interventionMiseAJour");
    await u.click(screen.getByRole("button", { name: "Voir la demande d'ambulance" }));
    expect(await screen.findByText(/Ambulance n° 1 : DEMANDEE/)).toBeInTheDocument();
    await u.click(screen.getByRole("button", { name: "Clôturer la fiche" }));
    expect(await screen.findByText("Fiche clôturée.")).toBeInTheDocument();
    expect(appels.some((a) => a.corps?.query?.includes("cloturerIntervention"))).toBe(true);
  });

  it("l'infirmier n'a pas le bouton de clôture", async () => {
    const ouverte = { id: "F1", alerteId: "A1", statut: "OUVERTE", gravite: "MODEREE", type: "RENDEZ_VOUS", couverture: "A_REGULARISER", referenceExterne: "5", patient: { id: "PAT-0002", nom: "Demo-B", prenom: "Salma" } };
    simulerServeur({ "POST /graphql": json({ data: { interventions: [ouverte] } }) });
    ouvrir("/interventions", { role: "INFIRMIER" });
    await screen.findByText("Rendez-vous urgent");
    expect(screen.queryByRole("button", { name: "Clôturer la fiche" })).not.toBeInTheDocument();
  });

  it("vérifie les droits CNAM par SOAP et affiche la faute du service", async () => {
    const droits =
      '<e:Envelope xmlns:e="http://schemas.xmlsoap.org/soap/envelope/"><e:Body><r><droits><droitsValides>true</droitsValides><tauxRemboursement>80</tauxRemboursement><motif>Droits ouverts, prise en charge PUBLIQUE (80 %)</motif></droits></r></e:Body></e:Envelope>';
    const faute =
      '<e:Envelope xmlns:e="http://schemas.xmlsoap.org/soap/envelope/"><e:Body><e:Fault><faultstring>Patient inconnu : PAT-9999</faultstring></e:Fault></e:Body></e:Envelope>';
    let n = 0;
    simulerServeur({
      "POST /ws/dossier": () => Promise.resolve(new Response(n++ === 0 ? droits : faute, { status: n === 1 ? 200 : 500 })),
    });
    const u = userEvent.setup();
    ouvrir("/droits", { role: "ADMINISTRATEUR" });
    await u.click(screen.getAllByRole("button", { name: "Vérifier" })[0]);
    expect(await screen.findByText(/remboursement à 80 %/)).toBeInTheDocument();
    const patient = screen.getAllByLabelText("Patient")[0];
    await u.clear(patient);
    await u.type(patient, "PAT-9999");
    await u.click(screen.getAllByRole("button", { name: "Vérifier" })[0]);
    expect(await screen.findByRole("alert")).toHaveTextContent("Patient inconnu : PAT-9999");
  });

  it("liste les processus de l'orchestrateur", async () => {
    simulerServeur({
      "GET /api/orchestration/processus": json([
        { alerteId: "8dca", patientId: "PAT-0001", gravite: "CRITIQUE", etape: "ACQUITTEE", statut: "TERMINE", couverture: "VALIDEE", type: "AMBULANCE", referenceExterne: "1", recueLe: "2026-12-01T20:46:17Z" },
      ]),
    });
    ouvrir("/processus", { role: "MEDECIN" });
    expect(await screen.findByText("ACQUITTEE")).toBeInTheDocument();
    expect(screen.getByText("AMBULANCE n° 1")).toBeInTheDocument();
  });

  it("ouvre un créneau (administrateur)", async () => {
    const appels = simulerServeur({
      "GET /api/portal/medecins": json({ total: 1, elements: [{ id: "MED-0001", nom: "Dr Demo-Un", specialite: "Cardiologie" }] }),
      "GET /api/portal/creneaux": json({ total: 0, elements: [] }),
      "POST /api/portal/creneaux": json({ id: 9 }, 201),
    });
    const u = userEvent.setup();
    ouvrir("/creneaux", { role: "ADMINISTRATEUR" });
    const medecin = await screen.findByLabelText("Médecin");
    await waitFor(() => expect(within(medecin).getAllByRole("option")).toHaveLength(2));
    await u.selectOptions(medecin, "MED-0001");
    await u.type(screen.getByLabelText("Début"), "2026-12-15T10:30");
    await u.click(screen.getByRole("button", { name: "Ouvrir le créneau" }));
    expect(await screen.findByText("Créneau ouvert.")).toBeInTheDocument();
    expect(appels.find((a) => a.cle === "POST /api/portal/creneaux").corps).toEqual({ medecinId: "MED-0001", debut: "2026-12-15T10:30", dureeMinutes: 30 });
  });
});
