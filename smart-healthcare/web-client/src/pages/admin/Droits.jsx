import { useState } from "react";
import { ACTES, PRISES_EN_CHARGE, comparerGaranties, verifierDroits } from "../../api/soap";
import { useAuth } from "../../auth/AuthContext";
import { Badge, Erreur } from "../../components/Etats";

const aujourdhui = () => new Date().toISOString().slice(0, 10);

function Option({ titre, option }) {
  return (
    <article className="carte">
      <h3>
        {titre} : {option.priseEnCharge}
      </h3>
      <p>Taux : {option.tauxRemboursement ? `${option.tauxRemboursement} %` : "—"}</p>
      <p>Part CNAM : {option.partCnam} · Reste à charge : {option.resteACharge}</p>
    </article>
  );
}

export default function Droits() {
  const { session } = useAuth();
  const [patientId, setPatientId] = useState("PAT-0001");
  const [codeActe, setCodeActe] = useState(ACTES[0][0]);
  const [dateSoin, setDateSoin] = useState(aujourdhui());
  const [priseA, setPriseA] = useState("PUBLIQUE");
  const [priseB, setPriseB] = useState("PRIVEE");
  const [droits, setDroits] = useState(null);
  const [comparaison, setComparaison] = useState(null);
  const [erreur, setErreur] = useState(null);

  async function lancer(action, enregistrer, evenement) {
    evenement.preventDefault();
    setErreur(null);
    enregistrer(null);
    try {
      enregistrer(await action());
    } catch (e) {
      setErreur(e.message);
    }
  }

  const champsCommuns = (
    <>
      <label>
        Patient
        <input value={patientId} pattern="PAT-[0-9]{4}" required onChange={(e) => setPatientId(e.target.value)} />
      </label>
      <label>
        Acte
        <select value={codeActe} onChange={(e) => setCodeActe(e.target.value)}>
          {ACTES.map(([code, libelle]) => (
            <option key={code} value={code}>
              {code} · {libelle}
            </option>
          ))}
        </select>
      </label>
    </>
  );

  return (
    <section>
      <h1>Droits et garanties (service SOAP)</h1>
      <Erreur message={erreur} />

      <h2>Vérifier les droits CNAM</h2>
      <form className="formulaire" onSubmit={(e) => lancer(() => verifierDroits(session.jeton, patientId, codeActe, dateSoin), setDroits, e)}>
        {champsCommuns}
        <label>
          Date du soin
          <input type="date" required value={dateSoin} onChange={(e) => setDateSoin(e.target.value)} />
        </label>
        <button type="submit">Vérifier</button>
      </form>
      {droits && (
        <article className="carte" aria-live="polite">
          <Badge valeur={droits.droitsValides ? "validee" : "refusee"} />{" "}
          {droits.droitsValides ? `Droits ouverts, remboursement à ${droits.tauxRemboursement} %` : "Droits non ouverts"}
          <p>{droits.motif}</p>
        </article>
      )}

      <h2>Comparer deux prises en charge</h2>
      <form className="formulaire" onSubmit={(e) => lancer(() => comparerGaranties(session.jeton, patientId, codeActe, priseA, priseB), setComparaison, e)}>
        {champsCommuns}
        <label>
          Option A
          <select value={priseA} onChange={(e) => setPriseA(e.target.value)}>
            {PRISES_EN_CHARGE.map((p) => (
              <option key={p}>{p}</option>
            ))}
          </select>
        </label>
        <label>
          Option B
          <select value={priseB} onChange={(e) => setPriseB(e.target.value)}>
            {PRISES_EN_CHARGE.map((p) => (
              <option key={p}>{p}</option>
            ))}
          </select>
        </label>
        <button type="submit">Comparer</button>
      </form>
      {comparaison && (
        <div aria-live="polite">
          <p>
            Acte {comparaison.codeActe} · montant {comparaison.montant} · écart de part CNAM (A − B) : <strong>{comparaison.ecartPartCnam}</strong>
          </p>
          <div className="grille">
            <Option titre="Option A" option={comparaison.optionA} />
            <Option titre="Option B" option={comparaison.optionB} />
          </div>
        </div>
      )}
    </section>
  );
}
