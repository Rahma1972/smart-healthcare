/** Courbe simple (SVG) d'une série de valeurs, la plus récente à droite. */
export default function Courbe({ valeurs, libelle, unite }) {
  const utiles = valeurs.filter((v) => typeof v === "number");
  if (utiles.length < 2) return <p className="aide">{libelle} : en attente de mesures…</p>;
  const largeur = 240;
  const hauteur = 60;
  const min = Math.min(...utiles);
  const max = Math.max(...utiles);
  const ecart = max - min || 1;
  const points = utiles
    .map((v, i) => `${(i / (utiles.length - 1)) * largeur},${hauteur - ((v - min) / ecart) * (hauteur - 8) - 4}`)
    .join(" ");
  return (
    <figure className="courbe">
      <svg viewBox={`0 0 ${largeur} ${hauteur}`} role="img" aria-label={`${libelle} : ${utiles[utiles.length - 1]} ${unite}`}>
        <polyline points={points} fill="none" stroke="currentColor" strokeWidth="2" />
      </svg>
      <figcaption>
        {libelle} : <strong>{utiles[utiles.length - 1]}</strong> {unite} (min {min}, max {max})
      </figcaption>
    </figure>
  );
}
