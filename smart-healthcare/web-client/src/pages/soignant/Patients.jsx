import { useState } from "react";
import { Link } from "react-router-dom";
import { listerPatients } from "../../api/graphql";
import { useAuth } from "../../auth/AuthContext";
import { Avertissement, Badge, Chargement, Erreur } from "../../components/Etats";
import { useChargement } from "../../components/hooks";

const SERVICES = ["Cardiologie", "Pneumologie", "Médecine générale", "Endocrinologie"];
const RISQUES = ["", "FAIBLE", "MODERE", "ELEVE"];

export default function Patients() {
  const { session } = useAuth();
  const [saisie, setSaisie] = useState({ serviceHospitalier: "", pathologie: "", niveauRisque: "" });
  const [filtre, setFiltre] = useState(null);
  const { donnees, erreur, chargement, recharger } = useChargement(
    () => listerPatients(session.jeton, filtre),
    [session.jeton, filtre],
  );

  function appliquer(evenement) {
    evenement.preventDefault();
    // Seuls les critères renseignés sont envoyés : le filtrage se fait côté service
    const criteres = Object.fromEntries(Object.entries(saisie).filter(([, v]) => v.trim()));
    setFiltre(Object.keys(criteres).length ? criteres : null);
  }

  const peutOuvrir = session.role === "MEDECIN";
  return (
    <section>
      <h1>Patients</h1>
      <form onSubmit={appliquer} className="ligne filtre">
        <label>
          Service
          <input
            list="services"
            value={saisie.serviceHospitalier}
            onChange={(e) => setSaisie({ ...saisie, serviceHospitalier: e.target.value })}
          />
          <datalist id="services">
            {SERVICES.map((s) => (
              <option key={s} value={s} />
            ))}
          </datalist>
        </label>
        <label>
          Pathologie
          <input value={saisie.pathologie} onChange={(e) => setSaisie({ ...saisie, pathologie: e.target.value })} />
        </label>
        <label>
          Niveau de risque
          <select value={saisie.niveauRisque} onChange={(e) => setSaisie({ ...saisie, niveauRisque: e.target.value })}>
            {RISQUES.map((r) => (
              <option key={r} value={r}>
                {r || "Tous"}
              </option>
            ))}
          </select>
        </label>
        <button type="submit">Filtrer</button>
      </form>
      {chargement && !donnees && <Chargement />}
      <Erreur message={erreur} surReessayer={recharger} />
      <Avertissement erreurs={donnees?.erreurs} />
      {donnees && (
        <table>
          <thead>
            <tr>
              <th>Patient</th>
              <th>Service</th>
              <th>Pathologie</th>
              <th>Risque</th>
            </tr>
          </thead>
          <tbody>
            {donnees.data.patients.map((p) => (
              <tr key={p.id}>
                <td>
                  {peutOuvrir ? <Link to={`/patients/${p.id}`}>{p.prenom} {p.nom}</Link> : `${p.prenom} ${p.nom}`}
                  <span className="aide"> {p.id}</span>
                </td>
                <td>{p.serviceHospitalier}</td>
                <td>{p.pathologie ?? "—"}</td>
                <td>
                  <Badge valeur={p.niveauRisque} />
                </td>
              </tr>
            ))}
            {donnees.data.patients.length === 0 && (
              <tr>
                <td colSpan={4}>Aucun patient ne correspond.</td>
              </tr>
            )}
          </tbody>
        </table>
      )}
    </section>
  );
}
