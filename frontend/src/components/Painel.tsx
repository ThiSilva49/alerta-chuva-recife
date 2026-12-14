"use client";

import dynamic from "next/dynamic";
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  API_URL,
  buscarDetalhe,
  buscarPainel,
  simular,
  type CodigoNivel,
  type Detalhe,
  type Painel as PainelDados,
  type ParametrosSimulacao,
  type RiscoBase,
  type RiscoBairro,
  type Terreno,
} from "@/lib/api";
import { NIVEIS, ORDEM_NIVEIS, TERRENOS, formatarHora, formatarMm } from "@/lib/niveis";
import GraficoBairro from "./GraficoBairro";
import Simulador, { CENARIOS } from "./Simulador";

// o Leaflet mexe em window ao ser importado: só pode carregar no navegador
const Mapa = dynamic(() => import("./Mapa"), {
  ssr: false,
  loading: () => <div className="grid h-full place-items-center text-sm text-tinta-suave">Carregando mapa…</div>,
});

type Modo = "agora" | "simular";

function Selo({ codigo, grande = false }: { codigo: CodigoNivel; grande?: boolean }) {
  const n = NIVEIS[codigo];
  return (
    <span
      className={`inline-flex items-center gap-1.5 whitespace-nowrap rounded-full font-semibold ${grande ? "px-3 py-1 text-sm" : "px-2 py-0.5 text-xs"}`}
      style={{ color: n.cor, background: n.fundo }}
    >
      <span className="size-2 rounded-full" style={{ background: n.cor }} aria-hidden />
      {n.rotulo}
    </span>
  );
}

function Indicador({ rotulo, valor }: { rotulo: string; valor: string }) {
  return (
    <div className="rounded-lg bg-papel px-3 py-2">
      <div className="text-[11px] uppercase tracking-wide text-tinta-suave">{rotulo}</div>
      <div className="font-mono text-base font-semibold tabular-nums">{valor}</div>
    </div>
  );
}

export default function Painel() {
  const [modo, setModo] = useState<Modo>("agora");
  const [painel, setPainel] = useState<PainelDados | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aoVivo, setAoVivo] = useState(false);
  const [selecionado, setSelecionado] = useState<string | null>(null);
  const [detalhe, setDetalhe] = useState<Detalhe | null>(null);
  const [filtroTerreno, setFiltroTerreno] = useState<Terreno | "TODOS">("TODOS");
  const [parametros, setParametros] = useState<ParametrosSimulacao>(CENARIOS[1].p);
  const [simulacao, setSimulacao] = useState<RiscoBase[] | null>(null);
  const [versao, setVersao] = useState(0); // muda quando o servidor avisa de rodada nova

  // risco real
  useEffect(() => {
    const ctrl = new AbortController();
    buscarPainel(ctrl.signal)
      .then((p) => {
        setPainel(p);
        setErro(null);
      })
      .catch((e: Error) => {
        if (e.name !== "AbortError") setErro(`Não consegui falar com a API em ${API_URL}. Ela está rodando?`);
      });
    return () => ctrl.abort();
  }, [versao]);

  // atualização em tempo real (Server-Sent Events)
  useEffect(() => {
    const fonte = new EventSource(`${API_URL}/api/eventos`);
    fonte.onopen = () => setAoVivo(true);
    fonte.addEventListener("conectado", () => setAoVivo(true));
    fonte.onerror = () => setAoVivo(false);
    fonte.addEventListener("rodada", () => setVersao((v) => v + 1));
    return () => fonte.close();
  }, []);

  // detalhe do bairro escolhido
  useEffect(() => {
    if (!selecionado || modo !== "agora") return;
    const ctrl = new AbortController();
    buscarDetalhe(selecionado, ctrl.signal)
      .then(setDetalhe)
      .catch(() => setDetalhe(null));
    return () => ctrl.abort();
  }, [selecionado, modo, versao]);

  // simulação, com um pequeno atraso para não chamar a API a cada pixel do controle
  useEffect(() => {
    if (modo !== "simular") return;
    const ctrl = new AbortController();
    const t = setTimeout(() => {
      simular(parametros, ctrl.signal)
        .then(setSimulacao)
        .catch((e: Error) => {
          if (e.name !== "AbortError") setErro("A simulação falhou. A API está rodando?");
        });
    }, 150);
    return () => {
      clearTimeout(t);
      ctrl.abort();
    };
  }, [modo, parametros]);

  const riscos: RiscoBase[] = useMemo(
    () => (modo === "agora" ? (painel?.bairros ?? []) : (simulacao ?? [])),
    [modo, painel, simulacao],
  );

  const totais = useMemo(() => {
    const t: Record<CodigoNivel, number> = { NORMAL: 0, ATENCAO: 0, ALERTA: 0, ALERTA_MAXIMO: 0 };
    riscos.forEach((r) => t[r.nivel.codigo]++);
    return t;
  }, [riscos]);

  const lista = riscos.filter((r) => filtroTerreno === "TODOS" || r.bairro.terreno === filtroTerreno);
  const escolhido = riscos.find((r) => r.bairro.slug === selecionado) ?? null;

  const selecionar = useCallback((slug: string) => setSelecionado((s) => (s === slug ? null : slug)), []);

  return (
    <div className="flex min-h-screen flex-col bg-papel text-tinta lg:h-screen">
      <header className="flex flex-wrap items-center gap-x-6 gap-y-3 border-b border-linha bg-white px-5 py-3">
        <div>
          <h1 className="font-titulo text-xl font-bold tracking-tight">
            Alerta Chuva <span className="text-mar">Recife</span>
          </h1>
          <p className="text-xs text-tinta-suave">Risco de alagamento e deslizamento por bairro, a partir da chuva e da maré</p>
        </div>

        <nav className="flex rounded-lg bg-papel p-1 text-sm" aria-label="Modo">
          {(["agora", "simular"] as Modo[]).map((m) => (
            <button
              key={m}
              onClick={() => setModo(m)}
              aria-pressed={modo === m}
              className={`rounded-md px-3 py-1.5 font-medium transition ${modo === m ? "bg-white shadow-sm" : "text-tinta-suave hover:text-tinta"}`}
            >
              {m === "agora" ? "Agora" : "Simular"}
            </button>
          ))}
        </nav>

        <div className="ml-auto flex items-center gap-2 text-xs text-tinta-suave">
          {modo === "agora" ? (
            <>
              <span className={`size-2 rounded-full ${aoVivo ? "bg-[#2b8a5e] animate-pulse" : "bg-[#9aa7b4]"}`} aria-hidden />
              {aoVivo ? "Ao vivo" : "Desconectado"}
              {painel?.calculadoEm && <span>· atualizado {formatarHora(painel.calculadoEm)}</span>}
            </>
          ) : (
            <span className="rounded bg-[#fdf3dc] px-2 py-0.5 font-medium text-[#8a5a12]">Cenário simulado, não é previsão</span>
          )}
        </div>
      </header>

      {erro && <div className="border-b border-[#f3c5c7] bg-[#fbe1e2] px-5 py-2 text-sm text-[#8c1c22]">{erro}</div>}

      <main className="grid flex-1 grid-cols-1 lg:min-h-0 lg:grid-cols-[1fr_420px]">
        <section className="relative h-[55vh] lg:h-auto" aria-label="Mapa de risco">
          <Mapa riscos={riscos} selecionado={selecionado} aoSelecionar={selecionar} />
          <div className="pointer-events-none absolute bottom-4 left-4 z-[500] rounded-lg bg-white/95 px-3 py-2 text-xs shadow">
            {ORDEM_NIVEIS.map((c) => (
              <div key={c} className="flex items-center gap-2">
                <span className="size-2.5 rounded-full" style={{ background: NIVEIS[c].cor }} />
                {NIVEIS[c].rotulo}
              </div>
            ))}
          </div>
        </section>

        <aside className="flex flex-col gap-4 overflow-y-auto border-l border-linha bg-white p-5">
          <div className="grid grid-cols-4 gap-2">
            {ORDEM_NIVEIS.map((c) => (
              <div key={c} className="rounded-lg px-2 py-2 text-center" style={{ background: NIVEIS[c].fundo }}>
                <div className="font-mono text-2xl font-bold tabular-nums" style={{ color: NIVEIS[c].cor }}>
                  {totais[c]}
                </div>
                <div className="text-[11px] leading-tight text-tinta">{NIVEIS[c].rotulo}</div>
              </div>
            ))}
          </div>

          {modo === "simular" && <Simulador valor={parametros} aoMudar={setParametros} />}

          {escolhido && (
            <article className="rounded-xl border border-linha p-4">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h2 className="font-titulo text-lg font-bold">{escolhido.bairro.nome}</h2>
                  <p className="text-xs text-tinta-suave">
                    RPA {escolhido.bairro.rpa} · {TERRENOS[escolhido.bairro.terreno]}
                  </p>
                </div>
                <Selo codigo={escolhido.nivel.codigo} grande />
              </div>

              <dl className="mt-3 grid grid-cols-2 gap-2 text-sm">
                <div className="flex items-center justify-between rounded-lg bg-papel px-3 py-2">
                  <dt>Alagamento</dt>
                  <dd><Selo codigo={escolhido.nivelAlagamento.codigo} /></dd>
                </div>
                <div className="flex items-center justify-between rounded-lg bg-papel px-3 py-2">
                  <dt>Deslizamento</dt>
                  <dd>
                    {escolhido.bairro.suscDeslizamento > 0 ? (
                      <Selo codigo={escolhido.nivelDeslizamento.codigo} />
                    ) : (
                      <span className="text-xs text-tinta-suave">sem encosta</span>
                    )}
                  </dd>
                </div>
              </dl>

              {modo === "agora" && "chuva3h" in escolhido && <Indicadores r={escolhido as RiscoBairro} />}

              {escolhido.motivos.length > 0 && (
                <ul className="mt-3 space-y-1 text-sm">
                  {escolhido.motivos.map((m) => (
                    <li key={m} className="flex gap-2">
                      <span className="text-tinta-suave">›</span>
                      {m}
                    </li>
                  ))}
                </ul>
              )}

              {modo === "agora" && detalhe?.atual.bairro.slug === escolhido.bairro.slug && (
                <div className="mt-4">
                  <h3 className="mb-1 text-xs font-semibold uppercase tracking-wide text-tinta-suave">
                    Chuva e maré: 24 h antes e depois
                  </h3>
                  <GraficoBairro serie={detalhe.serie} />
                </div>
              )}
            </article>
          )}

          <div>
            <div className="mb-2 flex items-center justify-between">
              <h2 className="text-sm font-semibold">Bairros {modo === "agora" ? "por gravidade" : "no cenário"}</h2>
              <select
                value={filtroTerreno}
                onChange={(e) => setFiltroTerreno(e.target.value as Terreno | "TODOS")}
                className="rounded-md border border-linha bg-white px-2 py-1 text-xs"
                aria-label="Filtrar por terreno"
              >
                <option value="TODOS">Todos os terrenos</option>
                {Object.entries(TERRENOS).map(([k, v]) => (
                  <option key={k} value={k}>{v}</option>
                ))}
              </select>
            </div>
            <ul className="divide-y divide-linha rounded-xl border border-linha">
              {lista.map((r) => (
                <li key={r.bairro.slug}>
                  <button
                    onClick={() => selecionar(r.bairro.slug)}
                    className={`flex w-full items-center justify-between gap-3 px-3 py-2 text-left text-sm transition hover:bg-papel ${r.bairro.slug === selecionado ? "bg-papel" : ""}`}
                  >
                    <span>
                      <span className="font-medium">{r.bairro.nome}</span>
                      <span className="ml-2 text-xs text-tinta-suave">{TERRENOS[r.bairro.terreno]}</span>
                    </span>
                    <Selo codigo={r.nivel.codigo} />
                  </button>
                </li>
              ))}
              {lista.length === 0 && <li className="px-3 py-4 text-sm text-tinta-suave">Nenhum bairro para mostrar.</li>}
            </ul>
          </div>

          <footer className="mt-auto text-xs leading-relaxed text-tinta-suave">
            Projeto de portfólio, não é um alerta oficial. Em emergência, ligue para a Defesa Civil do Recife: <strong>0800 081 3400</strong> ou 199.
            Dados: <a className="underline" href="https://open-meteo.com/" target="_blank" rel="noreferrer">Open-Meteo</a>.
          </footer>
        </aside>
      </main>
    </div>
  );
}

function Indicadores({ r }: { r: RiscoBairro }) {
  return (
    <div className="mt-3 grid grid-cols-3 gap-2">
      <Indicador rotulo="Últimas 3 h" valor={formatarMm(r.chuva3h)} />
      <Indicador rotulo="Últimas 24 h" valor={formatarMm(r.chuva24h)} />
      <Indicador rotulo="Últimos 3 dias" valor={formatarMm(r.chuva72h)} />
      <Indicador rotulo="Próximas 6 h" valor={formatarMm(r.previsao6h)} />
      <Indicador rotulo="Próximas 24 h" valor={formatarMm(r.previsao24h)} />
      <Indicador rotulo="Maré máx. 6 h" valor={r.mareMax6h == null ? "—" : `${r.mareMax6h.toLocaleString("pt-BR")} m`} />
    </div>
  );
}
