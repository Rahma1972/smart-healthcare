import { API_URL } from "../config";

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

let surNonAuthentifie = () => {};
export function definirSurNonAuthentifie(rappel) {
  surNonAuthentifie = rappel;
}

const MESSAGES = {
  401: "Session expirée ou jeton refusé : reconnectez-vous.",
  403: "Accès refusé : votre rôle ne permet pas cette opération.",
  404: "Ressource introuvable.",
  502: "Un service est indisponible.",
  503: "Un service est indisponible.",
  504: "Un service ne répond pas.",
};

async function messageDepuis(reponse) {
  try {
    const corps = await reponse.json();
    if (corps && (corps.detail || corps.message)) return corps.detail || corps.message;
  } catch {
  }
  return MESSAGES[reponse.status] || `Erreur ${reponse.status}`;
}

export async function appeler(chemin, { jeton, methode = "GET", corps, entetes = {}, texte = false } = {}) {
  const options = { method: methode, headers: { Accept: "application/json", ...entetes } };
  if (jeton) options.headers.Authorization = `Bearer ${jeton}`;
  if (corps !== undefined) {
    if (typeof corps === "string") {
      options.body = corps;
    } else {
      options.body = JSON.stringify(corps);
      options.headers["Content-Type"] = "application/json";
    }
  }
  let reponse;
  try {
    reponse = await fetch(API_URL + chemin, options);
  } catch {
    throw new ApiError(0, "La Gateway ne répond pas : vérifiez qu'elle est démarrée.");
  }
  if (reponse.status === 401 && jeton) surNonAuthentifie();
  if (!reponse.ok) throw new ApiError(reponse.status, await messageDepuis(reponse));
  if (reponse.status === 204) return null;
  return texte ? reponse.text() : reponse.json();
}

export async function appelerXml(chemin, { jeton, corps }) {
  let reponse;
  try {
    reponse = await fetch(API_URL + chemin, {
      method: "POST",
      headers: {
        "Content-Type": "text/xml; charset=utf-8",
        Accept: "text/xml",
        Authorization: `Bearer ${jeton}`,
      },
      body: corps,
    });
  } catch {
    throw new ApiError(0, "La Gateway ne répond pas : vérifiez qu'elle est démarrée.");
  }
  if (reponse.status === 401) surNonAuthentifie();
  const texte = await reponse.text();
  if (!reponse.ok) {
    const faute = new DOMParser()
      .parseFromString(texte, "text/xml")
      .getElementsByTagName("faultstring")[0];
    throw new ApiError(reponse.status, faute?.textContent || MESSAGES[reponse.status] || `Erreur ${reponse.status}`);
  }
  return texte;
}
