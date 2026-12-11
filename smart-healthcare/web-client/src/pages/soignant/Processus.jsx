import { useEffect } from "react";
import { listerProcessus } from "../../api/orchestration";
import { useAuth } from "../../auth/AuthContext";
import { Badge, Chargement, Erreur, dateHeure } from "../../components/Etats";
import { useChargement } from "../../components/hooks";

const ACTUALISATION_MS = 10_000;

export default function Processus() {
  const { session } = useAuth();
  const { donnees, erreur, chargement, recharger } = useChargement(
    () => listerProcessus(session.jeton),
    [session.jeton],
  );

  useEffect(() => {
    const minuteur = setInterval(recharger, ACTUALISATION_MS);
    return () => clearInterval(minuteur);
  }, [recharger]);

  return (
    <section>
      <h1>Processus de prise en charge</h1>
      <p>
        Une ligne par alerte traitée par l'orchestrateur (100 dernières). Mise à jour toutes les 10 secondes.{" "}
        <button type="button" onClick={recharger}>Actualiser</button>
      </p>
      {chargement && !donnees && <Chargement />}
      <Erreur message={erreur} surReessayer={recharger} />
      {donnees && (
        <table>
          <thead>
            <tr>
              <th>Reçue le</th>
              <th>Patient</th>
              <th>Gravité</th>
              <th>Étape</th>
              <th>Statut</th>
              <th>Couverture</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {donnees.map((p) => (
              <tr key={p.alerteId}>
                <td>{dateHeure(p.recueLe)}</td>
                <td>{p.patientId}</td>
                <td>
                  <Badge valeur={p.gravite} />
                </td>
                <td>{p.etape}</td>
                <td>
                  <Badge valeur={p.statut} />
                </td>
                <td>
                  <Badge valeur={p.couverture} />
                </td>
                <td>
                  {p.type ?? "—"} {p.referenceExterne ? `n° ${p.referenceExterne}` : ""}
                </td>
              </tr>
            ))}
            {donnees.length === 0 && (
              <tr>
                <td colSpan={7}>Aucun processus pour l'instant.</td>
              </tr>
            )}
          </tbody>
        </table>
      )}
    </section>
  );
}
