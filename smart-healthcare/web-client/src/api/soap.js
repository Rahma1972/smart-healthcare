import { appelerXml } from "./http";

const ENDPOINT = "/ws/dossier";
const NS = "http://healthcare.enicarthage.tn/dossier/v1";

export const ACTES = [
  ["CONS-GEN", "Consultation de médecine générale"],
  ["CONS-CARD", "Consultation de cardiologie"],
  ["CONS-URG", "Consultation d'urgence"],
  ["URG-DOM", "Intervention d'urgence à domicile"],
  ["ECG", "Électrocardiogramme"],
  ["BIO-NFS", "Numération formule sanguine"],
  ["RAD-THX", "Radiographie du thorax"],
  ["CHIR-MIN", "Petite chirurgie"],
];
export const PRISES_EN_CHARGE = ["PUBLIQUE", "PRIVEE", "REMBOURSEMENT"];

function echapper(valeur) {
  return String(valeur).replace(/[<>&"']/g, (c) => `&#${c.charCodeAt(0)};`);
}

function enveloppe(operation, champs) {
  const corps = Object.entries(champs)
    .map(([nom, valeur]) => `<${nom}>${echapper(valeur)}</${nom}>`)
    .join("");
  return (
    `<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:dos="${NS}">` +
    `<soapenv:Header/><soapenv:Body><dos:${operation}>${corps}</dos:${operation}></soapenv:Body></soapenv:Envelope>`
  );
}

/** Lit un élément par son nom local, quel que soit l'espace de noms. */
function texte(noeud, nom) {
  return noeud.getElementsByTagNameNS("*", nom)[0]?.textContent ?? null;
}

function lire(xml) {
  return new DOMParser().parseFromString(xml, "text/xml");
}

/** verifierDroitsCNAM : { droitsValides, tauxRemboursement, motif } */
export async function verifierDroits(jeton, patientId, codeActe, dateSoin) {
  const xml = await appelerXml(ENDPOINT, {
    jeton,
    corps: enveloppe("verifierDroitsCNAM", { patientId, codeActe, dateSoin }),
  });
  const doc = lire(xml);
  return {
    droitsValides: texte(doc, "droitsValides") === "true",
    tauxRemboursement: texte(doc, "tauxRemboursement"),
    motif: texte(doc, "motif"),
  };
}

function option(doc, nom) {
  const noeud = doc.getElementsByTagNameNS("*", nom)[0];
  return {
    priseEnCharge: texte(noeud, "priseEnCharge"),
    tauxRemboursement: texte(noeud, "tauxRemboursement"),
    partCnam: texte(noeud, "partCnam"),
    resteACharge: texte(noeud, "resteACharge"),
  };
}

/** comparerGaranties : taux et montants de deux prises en charge, et l'écart de part CNAM */
export async function comparerGaranties(jeton, patientId, codeActe, priseEnChargeA, priseEnChargeB) {
  const xml = await appelerXml(ENDPOINT, {
    jeton,
    corps: enveloppe("comparerGaranties", { patientId, codeActe, priseEnChargeA, priseEnChargeB }),
  });
  const doc = lire(xml);
  return {
    codeActe: texte(doc, "codeActe"),
    montant: texte(doc, "montant"),
    optionA: option(doc, "optionA"),
    optionB: option(doc, "optionB"),
    ecartPartCnam: texte(doc, "ecartPartCnam"),
  };
}
