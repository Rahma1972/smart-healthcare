import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { fermerAbonnements } from "../api/abonnements";
import { connecter } from "../api/auth";
import { definirSurNonAuthentifie } from "../api/http";

const CLE = "session";
const AuthContext = createContext(null);

// Le jeton reste dans sessionStorage : il disparaît à la fermeture de l'onglet.
function lireSession() {
  try {
    const session = JSON.parse(sessionStorage.getItem(CLE));
    return session && session.expireA > Date.now() ? session : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(lireSession);

  const deconnexion = useCallback(() => {
    fermerAbonnements();
    try {
      sessionStorage.removeItem(CLE);
    } catch {
      // stockage indisponible : la session n'était qu'en mémoire
    }
    setSession(null);
  }, []);

  const connexion = useCallback(async (identifiant, motDePasse) => {
    const reponse = await connecter(identifiant, motDePasse);
    const nouvelle = {
      jeton: reponse.jeton,
      role: reponse.role,
      patientId: reponse.patientId ?? null,
      identifiant,
      expireA: Date.now() + reponse.expireDans * 1000,
    };
    try {
      sessionStorage.setItem(CLE, JSON.stringify(nouvelle));
    } catch {
      // la session reste en mémoire
    }
    setSession(nouvelle);
    return nouvelle;
  }, []);

  useEffect(() => definirSurNonAuthentifie(deconnexion), [deconnexion]);

  // Déconnexion automatique à l'expiration du jeton
  useEffect(() => {
    if (!session) return undefined;
    const delai = Math.max(session.expireA - Date.now(), 0);
    const minuteur = setTimeout(deconnexion, Math.min(delai, 2_147_000_000));
    return () => clearTimeout(minuteur);
  }, [session, deconnexion]);

  const valeur = useMemo(() => ({ session, connexion, deconnexion }), [session, connexion, deconnexion]);
  return <AuthContext.Provider value={valeur}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
