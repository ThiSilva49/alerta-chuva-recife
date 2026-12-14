"use client";

import type { ParametrosSimulacao } from "@/lib/api";

export const CENARIOS: { nome: string; descricao: string; p: ParametrosSimulacao }[] = [
  { nome: "Chuva moderada + maré alta", descricao: "A maré segura a água na orla", p: { chuva3h: 12, previsao6h: 10, chuva72h: 40, previsao24h: 20, mare: 1.2 } },
  { nome: "Pancada forte", descricao: "Chuva intensa e rápida", p: { chuva3h: 25, previsao6h: 20, chuva72h: 40, previsao24h: 30, mare: 0.7 } },
  { nome: "Temporal + maré alta", descricao: "O pior cenário para a planície", p: { chuva3h: 45, previsao6h: 35, chuva72h: 90, previsao24h: 60, mare: 1.3 } },
  { nome: "Semana de inverno", descricao: "Dias seguidos de chuva: risco nos morros", p: { chuva3h: 8, previsao6h: 12, chuva72h: 180, previsao24h: 70, mare: 0.9 } },
];

const CONTROLES: { chave: keyof ParametrosSimulacao; rotulo: string; max: number; passo: number; unidade: string }[] = [
  { chave: "chuva3h", rotulo: "Choveu nas últimas 3 h", max: 120, passo: 1, unidade: "mm" },
  { chave: "previsao6h", rotulo: "Vai chover nas próximas 6 h", max: 120, passo: 1, unidade: "mm" },
  { chave: "chuva72h", rotulo: "Choveu nos últimos 3 dias", max: 400, passo: 5, unidade: "mm" },
  { chave: "previsao24h", rotulo: "Vai chover nas próximas 24 h", max: 200, passo: 5, unidade: "mm" },
  { chave: "mare", rotulo: "Maré mais alta (acima do nível médio)", max: 1.6, passo: 0.05, unidade: "m" },
];

interface Props {
  valor: ParametrosSimulacao;
  aoMudar: (p: ParametrosSimulacao) => void;
}

export default function Simulador({ valor, aoMudar }: Props) {
  return (
    <div className="space-y-5">
      <div className="grid grid-cols-2 gap-2">
        {CENARIOS.map((c) => (
          <button
            key={c.nome}
            onClick={() => aoMudar(c.p)}
            className="rounded-lg border border-linha bg-white px-3 py-2 text-left transition hover:border-tinta focus-visible:outline-2 focus-visible:outline-mar"
          >
            <span className="block text-sm font-semibold">{c.nome}</span>
            <span className="block text-xs text-tinta-suave">{c.descricao}</span>
          </button>
        ))}
      </div>

      <div className="space-y-4">
        {CONTROLES.map((c) => (
          <label key={c.chave} className="block">
            <span className="flex items-baseline justify-between text-sm">
              <span>{c.rotulo}</span>
              <span className="font-mono font-semibold tabular-nums">
                {valor[c.chave].toLocaleString("pt-BR", { maximumFractionDigits: 2 })} {c.unidade}
              </span>
            </span>
            <input
              type="range"
              min={c.chave === "mare" ? -0.5 : 0}
              max={c.max}
              step={c.passo}
              value={valor[c.chave]}
              onChange={(e) => aoMudar({ ...valor, [c.chave]: Number(e.target.value) })}
              className="mt-1 w-full accent-mar"
            />
          </label>
        ))}
      </div>
      <p className="text-xs text-tinta-suave">
        A simulação aplica a mesma chuva à cidade inteira e passa pelo mesmo cálculo do monitoramento real. Nada é gravado.
      </p>
    </div>
  );
}
