import { useEffect, useState } from "react";
import { lireProfil, modifierProfil } from "../../api/portail";
import { useAuth } from "../../auth/AuthContext";
import { Chargement, Erreur, Information } from "../../components/Etats";
import { useChargement, useMessage } from "../../components/hooks";

const CHAMPS = [
  ["telephone", "Téléphone", "tel"],
  ["email", "E-mail", "email"],
  ["adresse", "Adresse", "text"],
  ["ville", "Ville", "text"],
  ["contactUrgence", "Contact d'urgence", "text"],
];

export default function Profil() {
  const { session } = useAuth();
  const { donnees, erreur, chargement, recharger } = useChargement(
    () => lireProfil(session.jeton, session.patientId),
    [session.jeton, session.patientId],
  );
  const [formulaire, setFormulaire] = useState({});
  const { message, succes, erreur: echec, effacer } = useMessage();

  useEffect(() => {
    if (donnees) setFormulaire(Object.fromEntries(CHAMPS.map(([nom]) => [nom, donnees[nom] ?? ""])));
  }, [donnees]);

  async function enregistrer(evenement) {
    evenement.preventDefault();
    effacer();
    // Seuls les champs modifiés partent (PATCH) ; le serveur refuse les valeurs vides
    const modifications = {};
    for (const [nom] of CHAMPS) {
      const valeur = (formulaire[nom] ?? "").trim();
      if (valeur && valeur !== (donnees[nom] ?? "")) modifications[nom] = valeur;
    }
    if (Object.keys(modifications).length === 0) {
      echec("Aucune modification à enregistrer.");
      return;
    }
    try {
      await modifierProfil(session.jeton, session.patientId, modifications);
      succes("Coordonnées mises à jour.");
      recharger();
    } catch (e) {
      echec(e.message);
    }
  }

  if (chargement && !donnees) return <Chargement />;
  if (erreur) return <Erreur message={erreur} surReessayer={recharger} />;

  return (
    <section>
      <h1>Mon profil</h1>
      <p>
        {donnees.prenom} {donnees.nom} · dossier {donnees.id}
      </p>
      <form onSubmit={enregistrer} className="formulaire">
        {CHAMPS.map(([nom, libelle, type]) => (
          <label key={nom}>
            {libelle}
            <input
              type={type}
              value={formulaire[nom] ?? ""}
              onChange={(e) => setFormulaire({ ...formulaire, [nom]: e.target.value })}
            />
          </label>
        ))}
        <Information message={message} />
        <button type="submit">Enregistrer</button>
      </form>
    </section>
  );
}
