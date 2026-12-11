import { appeler } from "./http";

/** Consultation en lecture des instances du processus (100 dernières). */
export const listerProcessus = (jeton) => appeler("/api/orchestration/processus", { jeton });
