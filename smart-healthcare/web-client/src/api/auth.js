import { appeler } from "./http";

/** POST /api/auth/login : renvoie { jeton, type, expireDans, role, patientId? } */
export function connecter(identifiant, motDePasse) {
  return appeler("/api/auth/login", { methode: "POST", corps: { identifiant, motDePasse } });
}
