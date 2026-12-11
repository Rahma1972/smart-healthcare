import { useState } from "react";
import { listerCreneaux, listerMedecins, ouvrirCreneau } from "../../api/portail";
import { useAuth } from "../../auth/AuthContext";
import { Chargement, Erreur, Information, dateHeureLocale } from "../../components/Etats";
import { useChargement, useMessage } from "../../components/hooks";

export default function Creneaux() {
  const { session } = useAuth();
  const { jeton } = session;
  const medecins = useChargement(() => listerMedecins(jeton), [jeton]);
  const creneaux = useChargement(() => listerCreneaux(jeton), [jeton]);
  const [formulaire, setFormulaire] = useState({ medecinId: "", debut: "", dureeMinutes: 30 });
  const { message, succes, erreur: echec, effacer } = useMessage();

  async function ouvrir(evenement) {
    evenement.preventDefault();
    effacer();
    try {
      await ouvrirCreneau(jeton, {
        medecinId: formulaire.medecinId,
        debut: formulaire.debut,
        dureeMinutes: Number(formulaire.dureeMinutes),
      });
      succes("Créneau ouvert.");
      creneaux.recharger();
    } catch (e) {
      echec(e.message);
    }
  }

  return (
    <section>
      <h1>Gestion des créneaux</h1>
      <form onSubmit={ouvrir} className="formulaire">
        <label>
          Médecin
          <select required value={formulaire.medecinId} onChange={(e) => setFormulaire({ ...formulaire, medecinId: e.target.value })}>
            <option value="">Choisir…</option>
            {medecins.donnees?.map((m) => (
              <option key={m.id} value={m.id}>
                {m.nom} ({m.id})
              </option>
            ))}
          </select>
        </label>
        <label>
          Début
          <input type="datetime-local" required value={formulaire.debut} onChange={(e) => setFormulaire({ ...formulaire, debut: e.target.value })} />
        </label>
        <label>
          Durée (minutes)
          <input type="number" min="5" max="120" required value={formulaire.dureeMinutes} onChange={(e) => setFormulaire({ ...formulaire, dureeMinutes: e.target.value })} />
        </label>
        <Information message={message} />
        <button type="submit">Ouvrir le créneau</button>
      </form>

      <h2>Créneaux disponibles</h2>
      {creneaux.chargement && !creneaux.donnees && <Chargement />}
      <Erreur message={creneaux.erreur} surReessayer={creneaux.recharger} />
      <ul className="liste-cartes">
        {creneaux.donnees?.map((c) => (
          <li key={c.id} className="carte">
            {dateHeureLocale(c.debut)} · {c.dureeMinutes} min · {c.medecinId}
          </li>
        ))}
        {creneaux.donnees?.length === 0 && <li>Aucun créneau disponible.</li>}
      </ul>
    </section>
  );
}
