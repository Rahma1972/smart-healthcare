import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { abonner } from "../../api/abonnements";
import { ALERTE_ABONNEMENT } from "../../api/graphql";
import { useAuth } from "../../auth/AuthContext";
import { Badge, Erreur, dateHeure } from "../../components/Etats";

const MAXIMUM = 50;

export default function Alertes() {
  const { session } = useAuth();
  const [alertes, setAlertes] = useState([]);
  const [direct, setDirect] = useState(false);
  const [erreur, setErreur] = useState(null);

  useEffect(
    () =>
      abonner(session.jeton, ALERTE_ABONNEMENT, {}, {
        surMessage: (data) => setAlertes((liste) => [{ ...data.alerteRecue, recueLe: new Date() }, ...liste].slice(0, MAXIMUM)),
        surErreur: setErreur,
        surConnexion: setDirect,
      }),
    [session.jeton],
  );

  return (
    <section>
      <h1>Alertes en direct</h1>
      <p>
        Les alertes détectées par la télémétrie s'affichent ici dès leur réception.{" "}
        <span className={`voyant ${direct ? "actif" : ""}`}>{direct ? "En direct" : "Connexion…"}</span>
      </p>
      <Erreur message={erreur} />
      {alertes.length === 0 && <p>Aucune alerte reçue depuis l'ouverture de cette page.</p>}
      <ul className="liste-cartes">
        {alertes.map((a, rang) => (
          <li key={`${a.id}-${rang}`} className={`carte ${a.gravite === "CRITIQUE" ? "critique" : ""}`}>
            <div className="ligne">
              <Badge valeur={a.gravite} />
              <strong>{a.motif}</strong>
              <span className="aide">{dateHeure(a.recueLe)}</span>
            </div>
            <p>
              <Link to={`/patients/${a.patientId}`}>Patient {a.patientId}</Link>
              {a.mesure &&
                ` · FC ${a.mesure.frequenceCardiaque ?? "—"} bpm · SpO2 ${a.mesure.spo2 ?? "—"} % · FR ${a.mesure.frequenceRespiratoire ?? "—"}${a.mesure.chute ? " · chute" : ""}`}
            </p>
          </li>
        ))}
      </ul>
    </section>
  );
}
