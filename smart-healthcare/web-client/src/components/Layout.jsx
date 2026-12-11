import { NavLink, Outlet } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { LIBELLES_ROLES, ecransDuRole } from "../auth/roles";

export default function Layout() {
  const { session, deconnexion } = useAuth();
  return (
    <div className="application">
      <header className="entete">
        <strong className="marque">Smart Healthcare</strong>
        <nav aria-label="Navigation principale">
          {ecransDuRole(session.role).map((ecran) => (
            <NavLink key={ecran.chemin} to={ecran.chemin}>
              {ecran.libelle}
            </NavLink>
          ))}
        </nav>
        <div className="utilisateur">
          <span>
            {session.identifiant} · {LIBELLES_ROLES[session.role] ?? session.role}
          </span>
          <button type="button" onClick={deconnexion}>
            Se déconnecter
          </button>
        </div>
      </header>
      <main>
        <Outlet />
      </main>
    </div>
  );
}
