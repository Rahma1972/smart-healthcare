import { listerOrdonnances } from "../../api/portail";
import { useAuth } from "../../auth/AuthContext";
import { Chargement, Erreur } from "../../components/Etats";
import { useChargement } from "../../components/hooks";

export default function Ordonnances() {
  const { session } = useAuth();
  const { donnees, erreur, chargement, recharger } = useChargement(
    () => listerOrdonnances(session.jeton, session.patientId),
    [session.jeton, session.patientId],
  );

  if (chargement && !donnees) return <Chargement />;
  if (erreur) return <Erreur message={erreur} surReessayer={recharger} />;

  return (
    <section>
      <h1>Mes ordonnances</h1>
      {donnees.length === 0 && <p>Aucune ordonnance.</p>}
      {donnees.map((ordonnance) => (
        <article key={ordonnance.id} className="carte">
          <h2>
            Ordonnance du {new Date(ordonnance.dateEmission).toLocaleDateString("fr-FR")}
          </h2>
          <p>Prescrite par {ordonnance.medecinId}</p>
          <ul>
            {ordonnance.prescriptions.map((p) => (
              <li key={p.id}>
                <strong>{p.medicament}</strong> : {p.posologie}
                {p.dateFin && <> (jusqu'au {new Date(p.dateFin).toLocaleDateString("fr-FR")})</>}
              </li>
            ))}
          </ul>
        </article>
      ))}
    </section>
  );
}
