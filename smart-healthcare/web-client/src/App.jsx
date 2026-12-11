import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./auth/AuthContext";
import { accueil } from "./auth/roles";
import Layout from "./components/Layout";
import Protege from "./components/Protege";
import Connexion from "./pages/Connexion";
import Creneaux from "./pages/admin/Creneaux";
import Droits from "./pages/admin/Droits";
import Ordonnances from "./pages/patient/Ordonnances";
import Profil from "./pages/patient/Profil";
import RendezVous from "./pages/patient/RendezVous";
import Alertes from "./pages/soignant/Alertes";
import Fiche from "./pages/soignant/Fiche";
import Interventions from "./pages/soignant/Interventions";
import Patients from "./pages/soignant/Patients";
import Processus from "./pages/soignant/Processus";

export default function App() {
  const { session } = useAuth();
  return (
    <Routes>
      <Route path="/connexion" element={<Connexion />} />
      <Route element={<Protege />}>
        <Route element={<Layout />}>
          <Route path="/profil" element={<Profil />} />
          <Route path="/rendez-vous" element={<RendezVous />} />
          <Route path="/ordonnances" element={<Ordonnances />} />
          <Route path="/interventions" element={<Interventions />} />
          <Route path="/alertes" element={<Alertes />} />
          <Route path="/patients" element={<Patients />} />
          <Route path="/patients/:id" element={<Fiche />} />
          <Route path="/processus" element={<Processus />} />
          <Route path="/creneaux" element={<Creneaux />} />
          <Route path="/droits" element={<Droits />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to={session ? accueil(session.role) : "/connexion"} replace />} />
    </Routes>
  );
}
