"use client";

import {
  Bar,
  CartesianGrid,
  ComposedChart,
  Line,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import type { PontoSerie } from "@/lib/api";

const hora = (iso: string) => iso.slice(11, 13) + "h";

/** Chuva hora a hora (barras: cheias = observada, claras = prevista) e maré (linha). */
export default function GraficoBairro({ serie }: { serie: PontoSerie[] }) {
  if (serie.length === 0) {
    return <p className="text-sm text-tinta-suave">Sem série horária disponível ainda.</p>;
  }
  const agora = serie.find((p) => p.previsao)?.hora;
  const dados = serie.map((p) => ({
    hora: p.hora,
    observada: p.previsao ? null : p.chuva,
    prevista: p.previsao ? p.chuva : null,
    mare: p.mare,
  }));

  return (
    <div className="h-56 w-full">
      <ResponsiveContainer>
        <ComposedChart data={dados} margin={{ top: 8, right: 4, bottom: 0, left: -8 }}>
          <CartesianGrid stroke="#e3e8ee" vertical={false} />
          <XAxis dataKey="hora" tickFormatter={hora} interval={5} tick={{ fontSize: 11, fill: "#5b6b7b" }} />
          <YAxis
            yAxisId="chuva"
            domain={[0, (max: number) => Math.max(4, Math.ceil(max))]}
            tick={{ fontSize: 11, fill: "#5b6b7b" }}
            label={{ value: "mm/h", angle: -90, position: "insideLeft", offset: 18, fontSize: 11, fill: "#5b6b7b" }}
          />
          <YAxis
            yAxisId="mare"
            orientation="right"
            domain={[-1.5, 1.5]}
            tick={{ fontSize: 11, fill: "#1f6f9f" }}
            label={{ value: "maré (m)", angle: 90, position: "insideRight", offset: 10, fontSize: 11, fill: "#1f6f9f" }}
          />
          <Tooltip
            labelFormatter={(v) => `${String(v).slice(8, 10)}/${String(v).slice(5, 7)} ${hora(String(v))}`}
            formatter={(valor, nome) =>
              nome === "Maré" ? [`${Number(valor).toFixed(2)} m`, nome] : [`${Number(valor).toFixed(1)} mm`, nome]
            }
          />
          {agora && <ReferenceLine yAxisId="chuva" x={agora} stroke="#10202f" strokeDasharray="4 3" label={{ value: "agora", fontSize: 11, position: "top" }} />}
          <Bar yAxisId="chuva" dataKey="observada" name="Chuva observada" fill="#2a5d8f" radius={[2, 2, 0, 0]} />
          <Bar yAxisId="chuva" dataKey="prevista" name="Chuva prevista" fill="#9cc0e0" radius={[2, 2, 0, 0]} />
          <Line yAxisId="mare" dataKey="mare" name="Maré" stroke="#1f6f9f" strokeWidth={2} dot={false} type="monotone" />
        </ComposedChart>
      </ResponsiveContainer>
    </div>
  );
}
