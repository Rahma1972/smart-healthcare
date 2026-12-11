import { appeler } from "./http";

export const listerProcessus = (jeton) => appeler("/api/orchestration/processus", { jeton });
