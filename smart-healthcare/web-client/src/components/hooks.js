import { useCallback, useEffect, useRef, useState } from "react";

/**
 * Charge des données au montage de l'écran et à chaque rechargement.
 * « charger » reçoit un signal d'annulation logique : une réponse tardive d'un écran
 * quitté est ignorée.
 */
export function useChargement(charger, dependances = []) {
  const [etat, setEtat] = useState({ donnees: null, erreur: null, chargement: true });
  const compteur = useRef(0);

  const recharger = useCallback(async () => {
    const numero = ++compteur.current;
    setEtat((e) => ({ ...e, chargement: true, erreur: null }));
    try {
      const donnees = await charger();
      if (numero === compteur.current) setEtat({ donnees, erreur: null, chargement: false });
    } catch (e) {
      if (numero === compteur.current) setEtat({ donnees: null, erreur: e.message, chargement: false });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, dependances);

  useEffect(() => {
    recharger();
    return () => {
      compteur.current++;
    };
  }, [recharger]);

  return { ...etat, recharger };
}

/** Message d'action (succès ou erreur) à afficher sous un formulaire */
export function useMessage() {
  const [message, setMessage] = useState(null);
  return {
    message,
    succes: (texte) => setMessage({ type: "succes", texte }),
    erreur: (texte) => setMessage({ type: "erreur", texte }),
    effacer: () => setMessage(null),
  };
}
