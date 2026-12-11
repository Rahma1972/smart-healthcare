import { useState } from "react";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { accueil } from "../auth/roles";
import { Erreur } from "../components/Etats";

export default function Connexion() {
  const { session, connexion } = useAuth();
  const navigation = useNavigate();
  const lieu = useLocation();
  const [identifiant, setIdentifiant] = useState("");
  const [motDePasse, setMotDePasse] = useState("");
  const [erreur, setErreur] = useState(null);
  const [envoi, setEnvoi] = useState(false);

  if (session) return <Navigate to={accueil(session.role)} replace />;

  async function soumettre(evenement) {
    evenement.preventDefault();
    setErreur(null);
    setEnvoi(true);
    try {
      const ouverte = await connexion(identifiant.trim(), motDePasse);
      if (ouverte.role === "SERVICE") {
        setErreur("Ce compte technique ne sert pas à l'interface web.");
        return;
      }
      navigation(lieu.state?.depuis || accueil(ouverte.role), { replace: true });
    } catch (e) {
      setErreur(e.status === 401 ? "Identifiant ou mot de passe incorrect." : e.message);
    } finally {
      setEnvoi(false);
    }
  }

  return (
    <main className="connexion">
      <h1>Smart Healthcare</h1>
      <p>Plateforme d'hôpital connecté et de suivi à domicile</p>
      <form onSubmit={soumettre}>
        <label>
          Identifiant
          <input value={identifiant} onChange={(e) => setIdentifiant(e.target.value)} autoComplete="username" required />
        </label>
        <label>
          Mot de passe
          <input
            type="password"
            value={motDePasse}
            onChange={(e) => setMotDePasse(e.target.value)}
            autoComplete="current-password"
            required
          />
        </label>
        <Erreur message={erreur} />
        <button type="submit" disabled={envoi}>
          {envoi ? "Connexion…" : "Se connecter"}
        </button>
      </form>
    </main>
  );
}
