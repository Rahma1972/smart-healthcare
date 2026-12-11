import { useEffect, useState } from "react";
import { annuler, deplacer, listerCreneaux, listerMedecins, listerRendezVous, reserver } from "../../api/portail";
import { useAuth } from "../../auth/AuthContext";
import { Badge, Chargement, Erreur, Information, dateHeureLocale } from "../../components/Etats";
import { useChargement, useMessage } from "../../components/hooks";

export default function RendezVous() {
  const { session } = useAuth();
  const { jeton, patientId } = session;
  const liste = useChargement(() => listerRendezVous(jeton, patientId), [jeton, patientId]);
  const medecins = useChargement(() => listerMedecins(jeton), [jeton]);
  const [medecinId, setMedecinId] = useState("");
  const creneaux = useChargement(() => listerCreneaux(jeton, { medecinId }), [jeton, medecinId]);
  const [choix, setChoix] = useState("");
  const [motif, setMotif] = useState("");
  const [aDeplacer, setADeplacer] = useState(null);
  const { message, succes, erreur: echec, effacer } = useMessage();

  useEffect(() => setChoix(""), [medecinId]);

  async function agir(action, texteSucces) {
    effacer();
    try {
      await action();
      succes(texteSucces);
      setChoix("");
      setMotif("");
      setADeplacer(null);
    } catch (e) {
      echec(e.message);
    }
    // Un créneau pris par un autre patient doit disparaître de la liste
    liste.recharger();
    creneaux.recharger();
  }

  const reservation = (evenement) => {
    evenement.preventDefault();
    if (!choix) return echec("Choisissez un créneau.");
    return agir(() => reserver(jeton, patientId, Number(choix), motif.trim()), "Rendez-vous réservé.");
  };

  const lieu = (creneauId) => creneaux.donnees?.find((c) => c.id === creneauId);

  return (
    <section>
      <h1>Mes rendez-vous</h1>
      <Information message={message} />
      {liste.chargement && !liste.donnees && <Chargement />}
      <Erreur message={liste.erreur} surReessayer={liste.recharger} />
      {liste.donnees && liste.donnees.length === 0 && <p>Aucun rendez-vous.</p>}
      <ul className="liste-cartes">
        {liste.donnees?.map((rdv) => (
          <li key={rdv.id} className="carte">
            <strong>{dateHeureLocale(rdv.debut)}</strong> avec {rdv.medecinId}
            {rdv.urgence && <Badge valeur="critique" />}
            {rdv.motif && <p>Motif : {rdv.motif}</p>}
            {aDeplacer === rdv.id ? (
              <div className="ligne">
                <select aria-label="Nouveau créneau" value={choix} onChange={(e) => setChoix(e.target.value)}>
                  <option value="">Nouveau créneau…</option>
                  {creneaux.donnees?.map((c) => (
                    <option key={c.id} value={c.id}>
                      {dateHeureLocale(c.debut)} ({c.medecinId})
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  disabled={!choix}
                  onClick={() => agir(() => deplacer(jeton, rdv.id, Number(choix), rdv.motif), "Rendez-vous déplacé.")}
                >
                  Confirmer
                </button>
                <button type="button" className="lien" onClick={() => setADeplacer(null)}>
                  Annuler le déplacement
                </button>
              </div>
            ) : (
              <div className="ligne">
                <button type="button" onClick={() => setADeplacer(rdv.id)}>
                  Déplacer
                </button>
                <button
                  type="button"
                  className="danger"
                  onClick={() => agir(() => annuler(jeton, rdv.id), "Rendez-vous annulé.")}
                >
                  Annuler le rendez-vous
                </button>
              </div>
            )}
          </li>
        ))}
      </ul>

      <h2>Prendre un rendez-vous</h2>
      <form onSubmit={reservation} className="formulaire">
        <label>
          Médecin
          <select value={medecinId} onChange={(e) => setMedecinId(e.target.value)}>
            <option value="">Tous les médecins</option>
            {medecins.donnees?.map((m) => (
              <option key={m.id} value={m.id}>
                {m.nom} ({m.specialite})
              </option>
            ))}
          </select>
        </label>
        <label>
          Créneau disponible
          <select value={choix} onChange={(e) => setChoix(e.target.value)}>
            <option value="">Choisir…</option>
            {creneaux.donnees?.map((c) => (
              <option key={c.id} value={c.id}>
                {dateHeureLocale(c.debut)} ({c.medecinId}, {c.dureeMinutes} min)
              </option>
            ))}
          </select>
        </label>
        <Erreur message={creneaux.erreur} surReessayer={creneaux.recharger} />
        {creneaux.donnees && creneaux.donnees.length === 0 && <p>Aucun créneau disponible.</p>}
        <label>
          Motif (facultatif)
          <input value={motif} maxLength={200} onChange={(e) => setMotif(e.target.value)} />
        </label>
        <button type="submit">Réserver</button>
      </form>
      {choix && lieu(Number(choix)) && <p className="aide">Créneau choisi : {dateHeureLocale(lieu(Number(choix)).debut)}</p>}
    </section>
  );
}
