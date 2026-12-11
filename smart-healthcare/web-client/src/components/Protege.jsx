import { matchPath, Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { ECRANS, accueil } from "../auth/roles";

/** Route réservée aux utilisateurs connectés ; le rôle est contrôlé d'après la table des écrans. */
export default function Protege() {
  const { session } = useAuth();
  const lieu = useLocation();
  if (!session) return <Navigate to="/connexion" replace state={{ depuis: lieu.pathname }} />;
  const ecran = ECRANS.find((e) => matchPath({ path: e.chemin, end: true }, lieu.pathname));
  if (ecran && !ecran.roles.includes(session.role)) return <Navigate to={accueil(session.role)} replace />;
  return <Outlet />;
}
