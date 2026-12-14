export const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

export type CodigoNivel = "NORMAL" | "ATENCAO" | "ALERTA" | "ALERTA_MAXIMO";
export type Terreno = "PLANICIE" | "MORRO" | "ORLA";

export interface Nivel {
  codigo: CodigoNivel;
  rotulo: string;
}

export interface Bairro {
  slug: string;
  nome: string;
  rpa: number;
  terreno: Terreno;
  latitude: number;
  longitude: number;
  suscAlagamento: number;
  suscDeslizamento: number;
}

/** O que o mapa e a lista precisam: vale tanto para o risco real quanto para a simulação. */
export interface RiscoBase {
  bairro: Bairro;
  nivel: Nivel;
  nivelAlagamento: Nivel;
  nivelDeslizamento: Nivel;
  indiceAlagamento: number;
  indiceDeslizamento: number;
  motivos: string[];
}

export interface RiscoBairro extends RiscoBase {
  chuva3h: number;
  chuva24h: number;
  chuva72h: number;
  previsao6h: number;
  previsao24h: number;
  mareMax6h: number | null;
  calculadoEm: string;
}

export interface Painel {
  calculadoEm: string | null;
  totalPorNivel: Record<CodigoNivel, number>;
  bairros: RiscoBairro[];
}

export interface PontoSerie {
  hora: string;
  chuva: number;
  mare: number | null;
  previsao: boolean;
}

export interface Detalhe {
  atual: RiscoBairro;
  serie: PontoSerie[];
  historico: { calculadoEm: string; nivel: CodigoNivel; indiceAlagamento: number; indiceDeslizamento: number }[];
}

export interface ParametrosSimulacao {
  chuva3h: number;
  previsao6h: number;
  chuva72h: number;
  previsao24h: number;
  mare: number;
}

async function get<T>(caminho: string, signal?: AbortSignal): Promise<T> {
  const resp = await fetch(`${API_URL}${caminho}`, { signal, cache: "no-store" });
  if (!resp.ok) {
    throw new Error(`A API respondeu ${resp.status} em ${caminho}`);
  }
  return resp.json() as Promise<T>;
}

export const buscarPainel = (signal?: AbortSignal) => get<Painel>("/api/risco", signal);

export const buscarDetalhe = (slug: string, signal?: AbortSignal) =>
  get<Detalhe>(`/api/risco/${encodeURIComponent(slug)}`, signal);

export const simular = (p: ParametrosSimulacao, signal?: AbortSignal) => {
  const q = new URLSearchParams(Object.entries(p).map(([k, v]) => [k, String(v)]));
  return get<RiscoBase[]>(`/api/simulacao?${q}`, signal);
};
