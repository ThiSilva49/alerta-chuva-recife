import type { CodigoNivel, Terreno } from "./api";

/** Cores de alerta usuais (verde → vermelho). Contraste conferido contra fundo claro. */
export const NIVEIS: Record<CodigoNivel, { rotulo: string; cor: string; fundo: string; ordem: number }> = {
  NORMAL: { rotulo: "Normal", cor: "#2b8a5e", fundo: "#e6f4ec", ordem: 0 },
  ATENCAO: { rotulo: "Atenção", cor: "#b7791f", fundo: "#fdf3dc", ordem: 1 },
  ALERTA: { rotulo: "Alerta", cor: "#dd5b12", fundo: "#fde8dc", ordem: 2 },
  ALERTA_MAXIMO: { rotulo: "Alerta máximo", cor: "#c0262d", fundo: "#fbe1e2", ordem: 3 },
};

export const ORDEM_NIVEIS: CodigoNivel[] = ["ALERTA_MAXIMO", "ALERTA", "ATENCAO", "NORMAL"];

export const TERRENOS: Record<Terreno, string> = {
  PLANICIE: "Planície",
  MORRO: "Morro",
  ORLA: "Orla",
};

const mm = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 1 });

export const formatarMm = (v: number) => `${mm.format(v)} mm`;

export const formatarHora = (iso: string) =>
  new Date(iso).toLocaleString("pt-BR", {
    day: "2-digit",
    month: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    timeZone: "America/Recife",
  });
