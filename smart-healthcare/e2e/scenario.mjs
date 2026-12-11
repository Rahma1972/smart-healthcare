// Scénario de bout en bout : tout passe par la Gateway.
//   node e2e/scenario.mjs                 contrôles automatiques (sécurité, REST, SOAP, GraphQL, WebSocket)
//   node e2e/scenario.mjs --alerte        ajoute l'attente d'une vraie alerte envoyée par le capteur virtuel
// Variables : GATEWAY (défaut http://localhost:8080), DELAI_ALERTE (secondes, défaut 90).
// Aucune dépendance : Node 18 ou plus (le contrôle WebSocket demande Node 22 ou plus).

const GATEWAY = (process.env.GATEWAY ?? "http://localhost:8080").replace(/\/$/, "");
const AVEC_ALERTE = process.argv.includes("--alerte");
const DELAI_ALERTE = Number(process.env.DELAI_ALERTE ?? 90);
const NS = "http://healthcare.enicarthage.tn/dossier/v1";

const resultats = [];
async function verifier(libelle, fonction) {
  try {
    const detail = await fonction();
    resultats.push({ libelle, ok: true, detail });
    console.log(`  OK     ${libelle}${detail ? "  (" + detail + ")" : ""}`);
  } catch (e) {
    resultats.push({ libelle, ok: false, detail: e.message });
    console.log(`  ECHEC  ${libelle}\n         ${e.message}`);
  }
}
const exiger = (condition, message) => { if (!condition) throw new Error(message); };
const egal = (obtenu, attendu, quoi) => exiger(obtenu === attendu, `${quoi} : attendu ${attendu}, obtenu ${obtenu}`);
const titre = (t) => console.log(`\n${t}`);

async function http(chemin, { jeton, methode = "GET", corps, entetes = {} } = {}) {
  const h = { ...entetes };
  if (jeton) h.Authorization = `Bearer ${jeton}`;
  if (corps !== undefined && !h["Content-Type"]) h["Content-Type"] = "application/json";
  let reponse;
  try {
    reponse = await fetch(GATEWAY + chemin, {
      method: methode,
      headers: h,
      body: corps === undefined ? undefined : typeof corps === "string" ? corps : JSON.stringify(corps),
      signal: AbortSignal.timeout(15_000),
    });
  } catch (e) {
    throw new Error(`La Gateway ne répond pas sur ${GATEWAY} (${e.cause?.code ?? e.message})`);
  }
  const texte = await reponse.text();
  let json = null;
  try { json = JSON.parse(texte); } catch { /* pas du JSON */ }
  return { statut: reponse.status, texte, json };
}

async function connecter(identifiant, motDePasse) {
  const r = await http("/api/auth/login", { methode: "POST", corps: { identifiant, motDePasse } });
  egal(r.statut, 200, `connexion de ${identifiant}`);
  exiger(r.json?.jeton, "pas de jeton dans la réponse");
  return r.json;
}

/** Exige un statut 200 et, sinon, affiche le message du SOAP Fault renvoyé. */
function attendreSoap200(r) {
  if (r.statut === 200) return;
  const fault = /faultstring[^>]*>([^<]*)</.exec(r.texte)?.[1] ?? r.texte.slice(0, 200);
  throw new Error(`statut ${r.statut} au lieu de 200 : ${fault}`);
}
const aujourdhui = () => new Date().toISOString().slice(0, 10);
function soap(operation, champs) {
  const corps = Object.entries(champs).map(([n, v]) => `<${n}>${v}</${n}>`).join("");
  return `<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:dos="${NS}">`
    + `<soapenv:Header/><soapenv:Body><dos:${operation}>${corps}</dos:${operation}></soapenv:Body></soapenv:Envelope>`;
}
const appelSoap = (jeton, operation, champs) =>
  http("/ws/dossier", { jeton, methode: "POST", corps: soap(operation, champs),
    entetes: { "Content-Type": "text/xml; charset=utf-8", SOAPAction: '""' } });
const gql = (jeton, query, variables) => http("/graphql", { jeton, methode: "POST", corps: { query, variables } });

function ouvrirWebSocket(jeton) {
  return new Promise((resolve) => {
    const url = GATEWAY.replace(/^http/, "ws") + "/graphql";
    const ws = new WebSocket(url, "graphql-transport-ws");
    const fin = setTimeout(() => { try { ws.close(); } catch {} resolve({ delai: true }); }, 8000);
    ws.onopen = () => ws.send(JSON.stringify({ type: "connection_init", payload: jeton ? { Authorization: `Bearer ${jeton}` } : {} }));
    ws.onmessage = (m) => {
      const msg = JSON.parse(m.data);
      if (msg.type === "connection_ack") { clearTimeout(fin); ws.close(); resolve({ ack: true }); }
    };
    ws.onclose = (e) => { clearTimeout(fin); resolve({ code: e.code }); };
    ws.onerror = () => {};
  });
}

console.log(`Scénario de bout en bout sur ${GATEWAY}`);

titre("1. Passerelle et contrats publics");
await verifier("La Gateway répond (actuator/health)", async () => {
  const r = await http("/actuator/health");
  egal(r.statut, 200, "statut");
});
await verifier("Contrat WSDL public (/ws/dossier?wsdl)", async () => {
  const r = await http("/ws/dossier?wsdl");
  egal(r.statut, 200, "statut");
  exiger(r.texte.includes("definitions"), "ce n'est pas un WSDL");
});
await verifier("Contrat GraphQL public (/graphql/schema)", async () => {
  const r = await http("/graphql/schema");
  egal(r.statut, 200, "statut");
  exiger(r.texte.includes("type Query"), "schéma sans type Query");
});
for (const doc of ["portail", "authentification", "orchestration"]) {
  await verifier(`Contrat OpenAPI public (/docs/${doc})`, async () => {
    const r = await http(`/docs/${doc}`);
    egal(r.statut, 200, "statut");
    exiger(r.json?.openapi, "pas de champ openapi");
  });
}

titre("2. Authentification");
let patient, medecin, infirmier, admin;
await verifier("Mot de passe faux : 401", async () => {
  egal((await http("/api/auth/login", { methode: "POST", corps: { identifiant: "medecin", motDePasse: "faux" } })).statut, 401, "statut");
});
await verifier("Connexion des quatre rôles", async () => {
  patient = await connecter("patient", "patient-demo");
  medecin = await connecter("medecin", "medecin-demo");
  infirmier = await connecter("infirmier", "infirmier-demo");
  admin = await connecter("admin", "admin-demo");
  egal(patient.role, "PATIENT", "rôle patient");
  egal(medecin.role, "MEDECIN", "rôle médecin");
  egal(patient.patientId, "PAT-0001", "patientId");
});
if (!patient || !medecin || !infirmier || !admin) {
  console.log("\nConnexion impossible : les contrôles suivants sont impossibles. Vérifier que auth-service et la Gateway tournent.");
  process.exit(1);
}

titre("3. Sécurité (401 / 403)");
await verifier("Créneaux sans jeton : 401", async () => egal((await http("/api/portal/creneaux")).statut, 401, "statut"));
await verifier("Jeton falsifié : 401", async () =>
  egal((await http("/api/portal/creneaux", { jeton: patient.jeton.slice(0, -4) + "AAAA" })).statut, 401, "statut"));
await verifier("Patient lit son dossier : 200", async () =>
  egal((await http("/api/portal/patients/PAT-0001", { jeton: patient.jeton })).statut, 200, "statut"));
await verifier("Patient lit le dossier d'un autre : 403", async () =>
  egal((await http("/api/portal/patients/PAT-0002", { jeton: patient.jeton })).statut, 403, "statut"));
await verifier("Infirmier lit un profil du portail : 403", async () =>
  egal((await http("/api/portal/patients/PAT-0001", { jeton: infirmier.jeton })).statut, 403, "statut"));
await verifier("Patient ouvre un créneau (réservé à l'administrateur) : 403", async () =>
  egal((await http("/api/portal/creneaux", { jeton: patient.jeton, methode: "POST", corps: {} })).statut, 403, "statut"));
await verifier("Patient consulte les processus : 403", async () =>
  egal((await http("/api/orchestration/processus", { jeton: patient.jeton })).statut, 403, "statut"));
await verifier("Sans jeton, GraphQL : 401", async () =>
  egal((await gql(null, "{ __typename }")).statut, 401, "statut"));

titre("4. REST : rendez-vous du patient (CRUD)");
let rdv, creneaux;
await verifier("Créneaux libres du médecin MED-0001", async () => {
  const r = await http("/api/portal/creneaux?medecinId=MED-0001", { jeton: patient.jeton });
  egal(r.statut, 200, "statut");
  creneaux = (r.json?.elements ?? []).filter((c) => c.disponible);
  exiger(creneaux.length >= 2, `il faut au moins 2 créneaux libres (trouvés : ${creneaux.length}) ; redémarrer portal-service pour recréer les données`);
  return `${creneaux.length} libres`;
});
if (creneaux?.length >= 2) {
  await verifier("Réservation : 201", async () => {
    const r = await http("/api/portal/rendez-vous", { jeton: patient.jeton, methode: "POST",
      corps: { patientId: "PAT-0001", creneauId: creneaux[0].id, motif: "Test de bout en bout" } });
    egal(r.statut, 201, "statut");
    rdv = r.json;
    exiger(rdv?.id, "pas d'identifiant de rendez-vous");
    return `rendez-vous ${rdv.id}`;
  });
}
if (rdv) {
  await verifier("Le rendez-vous apparaît dans la liste", async () => {
    const r = await http("/api/portal/rendez-vous?patientId=PAT-0001", { jeton: patient.jeton });
    egal(r.statut, 200, "statut");
    exiger(r.json.elements.some((x) => x.id === rdv.id), "rendez-vous absent");
  });
  await verifier("Modification vers un autre créneau : 200", async () => {
    const r = await http(`/api/portal/rendez-vous/${rdv.id}`, { jeton: patient.jeton, methode: "PUT",
      corps: { creneauId: creneaux[1].id, motif: "Test reporté" } });
    egal(r.statut, 200, "statut");
    egal(r.json.creneauId, creneaux[1].id, "creneauId");
  });
  await verifier("Annulation : 204, puis le rendez-vous a disparu", async () => {
    egal((await http(`/api/portal/rendez-vous/${rdv.id}`, { jeton: patient.jeton, methode: "DELETE" })).statut, 204, "statut");
    const r = await http("/api/portal/rendez-vous?patientId=PAT-0001", { jeton: patient.jeton });
    exiger(!r.json.elements.some((x) => x.id === rdv.id), "rendez-vous encore présent");
  });
}

titre("5. SOAP : dossier patient et droits CNAM");
await verifier("Droits CNAM (administrateur) : droits valides, taux 80 ou 50", async () => {
  const r = await appelSoap(admin.jeton, "verifierDroitsCNAM", { patientId: "PAT-0001", codeActe: "CONS-GEN", dateSoin: aujourdhui() });
  attendreSoap200(r);
  exiger(/droitsValides[^>]*>true</.test(r.texte), "droitsValides n'est pas true");
  const taux = /tauxRemboursement[^>]*>(\d+)/.exec(r.texte)?.[1];
  exiger(["80", "50"].includes(taux), `taux inattendu : ${taux}`);
  return `taux ${taux} %`;
});
await verifier("Droits CNAM avec le jeton du médecin : SOAP Fault (accès refusé)", async () => {
  const r = await appelSoap(medecin.jeton, "verifierDroitsCNAM", { patientId: "PAT-0001", codeActe: "CONS-GEN", dateSoin: aujourdhui() });
  exiger(r.texte.includes("Fault"), `pas de Fault (statut ${r.statut})`);
});
await verifier("Patient inconnu : SOAP Fault", async () => {
  const r = await appelSoap(admin.jeton, "verifierDroitsCNAM", { patientId: "PAT-9999", codeActe: "CONS-GEN", dateSoin: aujourdhui() });
  exiger(r.texte.includes("Fault"), `pas de Fault (statut ${r.statut})`);
});
await verifier("Sans jeton, SOAP : 401", async () =>
  egal((await appelSoap(null, "verifierDroitsCNAM", { patientId: "PAT-0001", codeActe: "CONS-GEN", dateSoin: aujourdhui() })).statut, 401, "statut"));
await verifier("Comparaison des garanties (administrateur)", async () => {
  const r = await appelSoap(admin.jeton, "comparerGaranties", { patientId: "PAT-0001", codeActe: "CONS-CARD", priseEnChargeA: "PUBLIQUE", priseEnChargeB: "PRIVEE" });
  attendreSoap200(r);
  exiger(r.texte.includes("ecartPartCnam"), "pas d'écart dans la réponse");
});

titre("6. GraphQL : tableau de bord médical");
const requeteFiche = (champs) => `{ patient(id: "PAT-0001") { id nom prenom ${champs} } }`;
await verifier("Médecin : fiche complète en une requête", async () => {
  const r = await gql(medecin.jeton, requeteFiche("serviceHospitalier niveauRisque traitementEnCours { medicament } dernieresConstantes { frequenceCardiaque spo2 }"));
  egal(r.statut, 200, "statut");
  exiger(r.json?.data?.patient?.nom, `pas de nom : ${r.texte.slice(0, 200)}`);
  exiger(!r.json.errors, `erreurs : ${JSON.stringify(r.json.errors)}`);
});
await verifier("Infirmier : le nom oui, l'historique non (FORBIDDEN)", async () => {
  const r = await gql(infirmier.jeton, requeteFiche("historiqueSoins { code }"));
  exiger(r.json?.data?.patient?.nom, "le nom devrait être accessible");
  exiger(JSON.stringify(r.json.errors ?? []).includes("FORBIDDEN"), "erreur FORBIDDEN absente");
});
await verifier("Patient : GraphQL refusé", async () => {
  const r = await gql(patient.jeton, requeteFiche(""));
  exiger(r.statut === 403 || JSON.stringify(r.json?.errors ?? []).includes("FORBIDDEN") || !r.json?.data?.patient, "le patient a eu accès au dossier");
});
await verifier("Administrateur : filtrage dynamique des patients", async () => {
  const r = await gql(admin.jeton, "{ patients { id serviceHospitalier niveauRisque } }");
  egal(r.statut, 200, "statut");
  exiger(r.json?.data?.patients?.length > 0, `liste vide : ${r.texte.slice(0, 200)}`);
  return `${r.json.data.patients.length} patients`;
});

titre("7. GraphQL en temps réel (WebSocket)");
if (typeof WebSocket === "undefined") {
  console.log("  IGNORE Node trop ancien (WebSocket absent) : utiliser Node 22 ou plus pour ce contrôle");
} else {
  await verifier("Connexion WebSocket sans jeton : fermée avec le code 4401", async () => {
    const r = await ouvrirWebSocket(null);
    egal(r.code, 4401, "code de fermeture");
  });
  await verifier("Connexion WebSocket avec le jeton du médecin : connection_ack", async () => {
    const r = await ouvrirWebSocket(medecin.jeton);
    exiger(r.ack, `pas de connection_ack (${JSON.stringify(r)})`);
  });
}

titre("8. Orchestration");
let avant = [];
await verifier("Administrateur et médecin consultent les processus", async () => {
  const a = await http("/api/orchestration/processus", { jeton: admin.jeton });
  egal(a.statut, 200, "statut admin");
  exiger(Array.isArray(a.json), "la réponse n'est pas une liste");
  egal((await http("/api/orchestration/processus", { jeton: medecin.jeton })).statut, 200, "statut médecin");
  avant = a.json;
  return `${avant.length} instance(s)`;
});

if (AVEC_ALERTE) {
  titre("9. Alerte réelle : capteur gRPC → orchestrateur → SOAP → REST → GraphQL");
  const connus = new Set(avant.map((p) => p.alerteId));
  console.log("  >>> Lancer maintenant le capteur virtuel (scénario cardiaque), par exemple :");
  console.log("      CapteurSimulateur avec --scenario=cardiaque --capteur=CAP-0001");
  console.log(`  En attente d'une nouvelle alerte (${DELAI_ALERTE} s au plus)...`);
  let nouvelle = null;
  const limite = Date.now() + DELAI_ALERTE * 1000;
  while (Date.now() < limite && !nouvelle) {
    await new Promise((r) => setTimeout(r, 2000));
    const r = await http("/api/orchestration/processus", { jeton: admin.jeton });
    nouvelle = (r.json ?? []).find((p) => !connus.has(p.alerteId) && ["TERMINE", "ACTION_MANUELLE"].includes(p.statut)) ?? null;
  }
  await verifier("Une nouvelle alerte a été traitée jusqu'au bout", async () => {
    exiger(nouvelle, "aucune nouvelle instance terminée : le capteur est-il lancé, et telemetry-service et orchestrator-service tournent-ils ?");
    return `${nouvelle.alerteId}, patient ${nouvelle.patientId}, gravité ${nouvelle.gravite}, statut ${nouvelle.statut}`;
  });
  if (nouvelle) {
    await verifier("Étape SOAP : couverture vérifiée", async () => {
      exiger(nouvelle.couverture, "couverture absente");
      return `${nouvelle.couverture}${nouvelle.motifCouverture ? " : " + nouvelle.motifCouverture : ""}`;
    });
    await verifier("Étape REST : ambulance ou rendez-vous urgent", async () => {
      exiger(nouvelle.type && nouvelle.referenceExterne, `type ${nouvelle.type}, référence ${nouvelle.referenceExterne}`);
      return `${nouvelle.type} ${nouvelle.referenceExterne}`;
    });
    await verifier("Étape GraphQL : la fiche d'intervention est visible du médecin", async () => {
      const r = await gql(medecin.jeton, "{ interventions { id alerteId statut gravite type } }");
      egal(r.statut, 200, "statut");
      exiger((r.json?.data?.interventions ?? []).some((i) => i.alerteId === nouvelle.alerteId),
        `pas de fiche pour ${nouvelle.alerteId}`);
    });
  }
}

const echecs = resultats.filter((r) => !r.ok);
console.log(`\nRésultat : ${resultats.length - echecs.length} réussi(s), ${echecs.length} échec(s).`);
if (!AVEC_ALERTE) console.log("Étape non exécutée : l'alerte réelle (relancer avec --alerte).");
process.exit(echecs.length ? 1 : 0);
