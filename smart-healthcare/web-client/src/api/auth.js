import { appeler } from "./http";

export function connecter(identifiant, motDePasse) {
  return appeler("/api/auth/login", { methode: "POST", corps: { identifiant, motDePasse } });
}
