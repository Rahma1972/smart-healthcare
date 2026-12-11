import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { abonner } from "../../api/abonnements";
import { cloturerIntervention, INTERVENTION_ABONNEMENT, listerInterventions } from "../../api/graphql";
import { lireAmbulance } from "../../api/portail";
import { useAuth } from "../../auth/AuthContext";
import { Avertissement, Badge, Chargement, Erreur, Information } from "../../components/Etats";
import { useChargement, useMessage } from "../../components/hooks";

const STATUTS = ["", "OUVERTE", "INCOMPLETE", "CLOTUREE"];

/** Fusionne une mise à jour reçue en direct : remplace la fiche connue ou l'ajoute en tête. */
export function fusionner(liste, miseAJour, statutFiltre) {
  if (statutFiltre && miseAJour.statut !== statutFiltre) return liste.filter((i) => i.id !== miseAJour.id);
  const existe = liste.some((i) => i.id === miseAJour.id);
  return existe ? liste.map((i) => (i.id === miseAJour.id ? miseAJour : i)) : [miseAJour, ...liste];
}

export default function Interventions() {
  const { session } = useAuth();
  const { jeton, role } = session;
  const [statut, setStatut] = useState("OUVERTE");
  const [interventions, setInterventions] = useState([]);
  const [direct, setDirect] = useState(false);
  const [erreurDirect, setErreurDirect] = useState(null);
  const [ambulances, setAmbulances] = useState({});
  const { message, succes, erreur: echec, effacer } = useMessage();

  const chargement = useChargement(async () => {
    const resultat = await listerInterventions(jeton, statut);
    setInterventions(resultat.data.interventions ?? []);
    return resultat;
  }, [jeton, statut]);

  // Les fiches se mettent à jour sans recharger la page (souscription GraphQL)
  useEffect(
    () =>
      abonner(jeton, INTERVENTION_ABONNEMENT, {}, {
        surMessage: (data) => setInterventions((liste) => fusionner(liste, data.interventionMiseAJour, statut)),
        surErreur: setErreurDirect,
        surConnexion: setDirect,
      }),
    [jeton, statut],
  );

  async function cloturer(id) {
    effacer();
    try {
      await cloturerIntervention(jeton, id);
      succes("Fiche clôturée.");
      chargement.recharger();
    } catch (e) {
      echec(e.message);
    }
  }

  async function voirAmbulance(intervention) {
    try {
      const ambulance = await lireAmbulance(jeton, intervention.referenceExterne);
      setAmbulances((a) => ({ ...a, [intervention.id]: ambulance }));
    } catch (e) {
      setAmbulances((a) => ({ ...a, [intervention.id]: { erreur: e.message } }));
    }
  }

  return (
    <section>
      <h1>Interventions</h1>
      <div className="ligne">
        <label>
          Statut
          <select value={statut} onChange={(e) => setStatut(e.target.value)}>
            {STATUTS.map((s) => (
              <option key={s} value={s}>
                {s || "Tous"}
              </option>
            ))}
          </select>
        </label>
        <span className={`voyant ${direct ? "actif" : ""}`} title="Mises à jour en direct">
          {direct ? "En direct" : "Hors ligne"}
        </span>
      </div>
      <Erreur message={erreurDirect} />
      <Information message={message} />
      {chargement.chargement && !chargement.donnees && <Chargement />}
      <Erreur message={chargement.erreur} surReessayer={chargement.recharger} />
      <Avertissement erreurs={chargement.donnees?.erreurs} />
      {chargement.donnees && interventions.length === 0 && <p>Aucune intervention.</p>}
      <ul className="liste-cartes">
        {interventions.map((i) => (
          <li key={i.id} className="carte">
            <div className="ligne">
              <Badge valeur={i.gravite} />
              <Badge valeur={i.statut} />
              <strong>{i.type === "AMBULANCE" ? "Ambulance" : "Rendez-vous urgent"}</strong>
            </div>
            <p>
              Patient :{" "}
              <Link to={`/patients/${i.patient.id}`}>
                {i.patient.prenom} {i.patient.nom} ({i.patient.id})
              </Link>
            </p>
            <p>
              Couverture : <Badge valeur={i.couverture} /> · Référence : {i.referenceExterne ?? "—"}
            </p>
            <div className="ligne">
              {i.type === "AMBULANCE" && i.referenceExterne && (
                <button type="button" onClick={() => voirAmbulance(i)}>
                  Voir la demande d'ambulance
                </button>
              )}
              {role === "MEDECIN" && i.statut !== "CLOTUREE" && (
                <button type="button" className="danger" onClick={() => cloturer(i.id)}>
                  Clôturer la fiche
                </button>
              )}
            </div>
            {ambulances[i.id]?.erreur && <p className="erreur-texte">{ambulances[i.id].erreur}</p>}
            {ambulances[i.id]?.id && (
              <p className="aide">
                Ambulance n° {ambulances[i.id].id} : {ambulances[i.id].statut}, {ambulances[i.id].adresse}
                {ambulances[i.id].motif && ` (${ambulances[i.id].motif})`}
              </p>
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}
