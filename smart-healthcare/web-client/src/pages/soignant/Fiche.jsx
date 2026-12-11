import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { abonner } from "../../api/abonnements";
import { CONSTANTES_ABONNEMENT, lirePatient } from "../../api/graphql";
import { useAuth } from "../../auth/AuthContext";
import Courbe from "../../components/Courbe";
import { Avertissement, Badge, Chargement, Erreur, dateHeure } from "../../components/Etats";
import { useChargement } from "../../components/hooks";

const MAXIMUM_POINTS = 30;

function Constante({ constante }) {
  if (!constante) return <p>Aucune mesure.</p>;
  return (
    <p>
      FC <strong>{constante.frequenceCardiaque ?? "—"}</strong> bpm · SpO2 <strong>{constante.spo2 ?? "—"}</strong> % ·
      FR <strong>{constante.frequenceRespiratoire ?? "—"}</strong> /min
      {constante.chute && <> · <Badge valeur="critique" /> chute</>}
      <span className="aide"> ({dateHeure(constante.horodatage)})</span>
    </p>
  );
}

/** Suivi en direct des constantes d'un patient (souscription GraphQL « constantes »). */
function SuiviDirect({ jeton, patientId }) {
  const [actif, setActif] = useState(false);
  const [mesures, setMesures] = useState([]);
  const [erreur, setErreur] = useState(null);

  useEffect(() => {
    if (!actif) return undefined;
    setMesures([]);
    return abonner(jeton, CONSTANTES_ABONNEMENT, { patientId }, {
      surMessage: (data) => setMesures((m) => [...m, data.constantes].slice(-MAXIMUM_POINTS)),
      surErreur: setErreur,
    });
  }, [actif, jeton, patientId]);

  return (
    <section className="carte">
      <h2>Suivi en direct</h2>
      <button type="button" onClick={() => { setErreur(null); setActif(!actif); }}>
        {actif ? "Arrêter le suivi" : "Suivre en direct"}
      </button>
      <Erreur message={erreur} />
      {actif && (
        <>
          <Courbe valeurs={mesures.map((m) => m.frequenceCardiaque)} libelle="Fréquence cardiaque" unite="bpm" />
          <Courbe valeurs={mesures.map((m) => m.spo2)} libelle="SpO2" unite="%" />
          {mesures.length > 0 && <Constante constante={mesures[mesures.length - 1]} />}
        </>
      )}
    </section>
  );
}

export default function Fiche() {
  const { id } = useParams();
  const { session } = useAuth();
  const { jeton, role } = session;
  const { donnees, erreur, chargement, recharger } = useChargement(
    () => lirePatient(jeton, role, id),
    [jeton, role, id],
  );

  if (chargement && !donnees) return <Chargement />;
  if (erreur) return <Erreur message={erreur} surReessayer={recharger} />;
  const p = donnees.data.patient;
  if (!p) return <p>Patient inconnu.</p>;
  const medecin = role === "MEDECIN";

  return (
    <section>
      <p>
        <Link to={medecin ? "/patients" : "/interventions"}>← Retour</Link>
      </p>
      <h1>
        {p.prenom ?? ""} {p.nom ?? ""} <span className="aide">{p.id}</span>
      </h1>
      <Avertissement erreurs={donnees.erreurs} />
      <p>
        {p.serviceHospitalier} · {p.pathologie ?? "pas de pathologie suivie"} · risque <Badge valeur={p.niveauRisque} />
      </p>

      <div className="grille">
        <article className="carte">
          <h2>Dernières constantes</h2>
          <Constante constante={p.dernieresConstantes} />
        </article>
        <SuiviDirect jeton={jeton} patientId={p.id} />
        <article className="carte">
          <h2>Alertes récentes</h2>
          {p.alertesRecentes?.length ? (
            <ul>
              {p.alertesRecentes.map((a) => (
                <li key={a.id}>
                  <Badge valeur={a.gravite} /> {a.motif}
                </li>
              ))}
            </ul>
          ) : (
            <p>Aucune alerte.</p>
          )}
        </article>
        {medecin && (
          <>
            <article className="carte">
              <h2>Dossier certifié</h2>
              <p>Né(e) le {p.dateNaissance ?? "—"} · groupe sanguin {p.groupeSanguin ?? "—"}</p>
              <p>Allergies : {p.allergies?.length ? p.allergies.join(", ") : "aucune"}</p>
              <p>Antécédents : {p.antecedents?.length ? p.antecedents.join(", ") : "aucun"}</p>
            </article>
            <article className="carte">
              <h2>Coordonnées</h2>
              <p>
                {p.telephone ?? "—"} · {p.adresse ?? "—"}, {p.ville ?? "—"}
              </p>
              <p>Contact d'urgence : {p.contactUrgence ?? "—"}</p>
            </article>
            <article className="carte">
              <h2>Traitement en cours</h2>
              {p.traitementEnCours?.length ? (
                <ul>
                  {p.traitementEnCours.map((t) => (
                    <li key={t.id}>
                      <strong>{t.medicament}</strong> : {t.posologie}
                      {t.dateFin && ` (jusqu'au ${t.dateFin})`}
                    </li>
                  ))}
                </ul>
              ) : (
                <p>Aucun traitement.</p>
              )}
            </article>
            <article className="carte">
              <h2>Historique de soins</h2>
              {p.historiqueSoins?.length ? (
                <ul>
                  {p.historiqueSoins.map((a, rang) => (
                    <li key={`${a.code}-${a.date}-${rang}`}>
                      {a.date} · {a.code} · {a.libelle}
                    </li>
                  ))}
                </ul>
              ) : (
                <p>Aucun acte.</p>
              )}
            </article>
          </>
        )}
      </div>
    </section>
  );
}
