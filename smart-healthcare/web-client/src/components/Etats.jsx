export function Chargement({ texte = "Chargement…" }) {
  return (
    <p className="chargement" role="status">
      {texte}
    </p>
  );
}

export function Erreur({ message, surReessayer }) {
  if (!message) return null;
  return (
    <div className="bandeau erreur" role="alert">
      <span>{message}</span>
      {surReessayer && (
        <button type="button" className="lien" onClick={surReessayer}>
          Réessayer
        </button>
      )}
    </div>
  );
}

export function Information({ message }) {
  if (!message) return null;
  return (
    <div className={`bandeau ${message.type}`} role={message.type === "erreur" ? "alert" : "status"}>
      {message.texte}
    </div>
  );
}

/** Erreurs partielles GraphQL : le reste de la page reste utilisable */
export function Avertissement({ erreurs }) {
  if (!erreurs || erreurs.length === 0) return null;
  return (
    <div className="bandeau avertissement" role="status">
      Certaines informations sont indisponibles : {erreurs.join(" ; ")}
    </div>
  );
}

export function Badge({ valeur }) {
  if (!valeur) return null;
  return <span className={`badge ${String(valeur).toLowerCase()}`}>{String(valeur).replace("_", " ")}</span>;
}

export const dateHeure = (iso) =>
  iso ? new Date(iso).toLocaleString("fr-FR", { dateStyle: "short", timeStyle: "short" }) : "—";

// LocalDateTime du portail (sans fuseau) : affichée telle quelle, sans conversion
export const dateHeureLocale = (iso) =>
  iso ? new Date(iso).toLocaleString("fr-FR", { dateStyle: "full", timeStyle: "short" }) : "—";
