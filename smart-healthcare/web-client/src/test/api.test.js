import { afterEach, describe, expect, it, vi } from "vitest";
import { ApiError, appeler, definirSurNonAuthentifie } from "../api/http";
import { executer, requeteFiche } from "../api/graphql";
import { comparerGaranties, verifierDroits } from "../api/soap";
import { fusionner } from "../pages/soignant/Interventions";
import { json, simulerServeur } from "./aide";

afterEach(() => vi.unstubAllGlobals());

describe("appel HTTP par la Gateway", () => {
  it("ajoute le jeton et lit le message d'erreur du service", async () => {
    const appels = simulerServeur({
      "GET /api/portal/medecins": json({ status: 409, detail: "Créneau déjà pris" }, 409),
    });
    await expect(appeler("/api/portal/medecins", { jeton: "abc" })).rejects.toMatchObject({
      status: 409,
      message: "Créneau déjà pris",
    });
    expect(appels[0].options.headers.Authorization).toBe("Bearer abc");
    expect(appels[0].url).toBe("http://localhost:8080/api/portal/medecins");
  });

  it("signale une session refusée (401) pour revenir à la connexion", async () => {
    simulerServeur({ "GET /api/portal/medecins": json({}, 401) });
    const rappel = vi.fn();
    definirSurNonAuthentifie(rappel);
    await expect(appeler("/api/portal/medecins", { jeton: "expire" })).rejects.toBeInstanceOf(ApiError);
    expect(rappel).toHaveBeenCalledOnce();
    definirSurNonAuthentifie(() => {});
  });

  it("explique que la Gateway est arrêtée", async () => {
    vi.stubGlobal("fetch", vi.fn(() => Promise.reject(new TypeError("Failed to fetch"))));
    await expect(appeler("/x")).rejects.toMatchObject({ status: 0, message: expect.stringContaining("Gateway") });
  });

  it("renvoie null pour une réponse 204", async () => {
    simulerServeur({ "DELETE /api/portal/rendez-vous/3": json(null, 204) });
    expect(await appeler("/api/portal/rendez-vous/3", { methode: "DELETE", jeton: "j" })).toBeNull();
  });
});

describe("GraphQL", () => {
  it("la fiche de l'infirmier ne demande pas les champs réservés au médecin", () => {
    const infirmier = requeteFiche("INFIRMIER");
    expect(infirmier).toContain("dernieresConstantes");
    for (const champ of ["historiqueSoins", "traitementEnCours", "allergies", "telephone"]) {
      expect(infirmier).not.toContain(champ);
    }
    expect(requeteFiche("MEDECIN")).toContain("historiqueSoins");
  });

  it("garde les données et signale les erreurs partielles", async () => {
    simulerServeur({
      "POST /graphql": json({ data: { patient: { id: "PAT-0001" } }, errors: [{ message: "Service portail indisponible" }] }),
    });
    const resultat = await executer("j", "query { patient }");
    expect(resultat.data.patient.id).toBe("PAT-0001");
    expect(resultat.erreurs).toEqual(["Service portail indisponible"]);
  });

  it("échoue quand il n'y a aucune donnée", async () => {
    simulerServeur({ "POST /graphql": json({ data: null, errors: [{ message: "Forbidden" }] }) });
    await expect(executer("j", "query { x }")).rejects.toThrow("Forbidden");
  });
});

describe("fusion des interventions reçues en direct", () => {
  const a = { id: "1", statut: "OUVERTE" };
  it("remplace une fiche connue et ajoute une nouvelle en tête", () => {
    expect(fusionner([a], { id: "1", statut: "OUVERTE", gravite: "CRITIQUE" }, "OUVERTE")[0].gravite).toBe("CRITIQUE");
    expect(fusionner([a], { id: "2", statut: "OUVERTE" }, "OUVERTE").map((i) => i.id)).toEqual(["2", "1"]);
  });
  it("retire une fiche qui ne correspond plus au filtre", () => {
    expect(fusionner([a], { id: "1", statut: "CLOTUREE" }, "OUVERTE")).toEqual([]);
    expect(fusionner([a], { id: "1", statut: "CLOTUREE" }, "")).toHaveLength(1);
  });
});

describe("SOAP", () => {
  const reponseDroits =
    '<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body>' +
    '<ns2:verifierDroitsCNAMResponse xmlns:ns2="http://healthcare.enicarthage.tn/dossier/v1"><droits>' +
    "<droitsValides>true</droitsValides><tauxRemboursement>80</tauxRemboursement><motif>Droits ouverts</motif>" +
    "</droits></ns2:verifierDroitsCNAMResponse></soap:Body></soap:Envelope>";

  it("envoie une enveloppe SOAP avec le jeton et lit la réponse", async () => {
    const appels = simulerServeur({
      "POST /ws/dossier": () => Promise.resolve(new Response(reponseDroits, { status: 200 })),
    });
    const droits = await verifierDroits("jeton-admin", "PAT-0001", "CONS-CARD", "2026-11-20");
    expect(droits).toEqual({ droitsValides: true, tauxRemboursement: "80", motif: "Droits ouverts" });
    expect(appels[0].options.headers.Authorization).toBe("Bearer jeton-admin");
    expect(appels[0].options.headers["Content-Type"]).toContain("text/xml");
    expect(appels[0].corps).toContain("<dos:verifierDroitsCNAM>");
    expect(appels[0].corps).toContain("<patientId>PAT-0001</patientId>");
  });

  it("protège le XML contre les caractères spéciaux", async () => {
    const appels = simulerServeur({
      "POST /ws/dossier": () => Promise.resolve(new Response(reponseDroits, { status: 200 })),
    });
    await verifierDroits("j", "<PAT&0001>", "CONS-GEN", "2026-11-20");
    expect(appels[0].corps).not.toContain("<PAT&0001>");
    expect(appels[0].corps).toContain("&#60;PAT&#38;0001&#62;");
  });

  it("transforme un SOAP Fault en message lisible", async () => {
    const faute =
      '<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body><soap:Fault>' +
      "<faultcode>soap:Server</faultcode><faultstring>Patient inconnu : PAT-9999</faultstring></soap:Fault></soap:Body></soap:Envelope>";
    simulerServeur({ "POST /ws/dossier": () => Promise.resolve(new Response(faute, { status: 500 })) });
    await expect(verifierDroits("j", "PAT-9999", "ECG", "2026-11-20")).rejects.toMatchObject({
      message: "Patient inconnu : PAT-9999",
    });
  });

  it("lit la comparaison de deux garanties", async () => {
    const option = (pec, taux, part, reste) =>
      `<priseEnCharge>${pec}</priseEnCharge><tauxRemboursement>${taux}</tauxRemboursement><partCnam>${part}</partCnam><resteACharge>${reste}</resteACharge>`;
    const xml =
      '<e:Envelope xmlns:e="http://schemas.xmlsoap.org/soap/envelope/"><e:Body><r><comparaison><codeActe>ECG</codeActe><montant>60.000</montant>' +
      `<optionA>${option("PUBLIQUE", 80, "48.000", "12.000")}</optionA><optionB>${option("PRIVEE", 50, "30.000", "30.000")}</optionB>` +
      "<ecartPartCnam>18.000</ecartPartCnam></comparaison></r></e:Body></e:Envelope>";
    simulerServeur({ "POST /ws/dossier": () => Promise.resolve(new Response(xml, { status: 200 })) });
    const c = await comparerGaranties("j", "PAT-0001", "ECG", "PUBLIQUE", "PRIVEE");
    expect(c.optionA).toMatchObject({ priseEnCharge: "PUBLIQUE", tauxRemboursement: "80", partCnam: "48.000" });
    expect(c.optionB.priseEnCharge).toBe("PRIVEE");
    expect(c.ecartPartCnam).toBe("18.000");
  });
});
