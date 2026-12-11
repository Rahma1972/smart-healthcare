import { useCallback, useEffect, useRef, useState } from "react";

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
  }, dependances);

  useEffect(() => {
    recharger();
    return () => {
      compteur.current++;
    };
  }, [recharger]);

  return { ...etat, recharger };
}

export function useMessage() {
  const [message, setMessage] = useState(null);
  return {
    message,
    succes: (texte) => setMessage({ type: "succes", texte }),
    erreur: (texte) => setMessage({ type: "erreur", texte }),
    effacer: () => setMessage(null),
  };
}
