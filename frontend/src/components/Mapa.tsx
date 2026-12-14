"use client";

import "leaflet/dist/leaflet.css";
import { CircleMarker, MapContainer, TileLayer, Tooltip } from "react-leaflet";
import type { RiscoBase } from "@/lib/api";
import { NIVEIS } from "@/lib/niveis";

const CENTRO_RECIFE: [number, number] = [-8.065, -34.918];

interface Props {
  riscos: RiscoBase[];
  selecionado: string | null;
  aoSelecionar: (slug: string) => void;
}

export default function Mapa({ riscos, selecionado, aoSelecionar }: Props) {
  // pinta os mais graves por último, para ficarem por cima
  const ordenados = [...riscos].sort((a, b) => NIVEIS[a.nivel.codigo].ordem - NIVEIS[b.nivel.codigo].ordem);

  return (
    <MapContainer
      center={CENTRO_RECIFE}
      zoom={13}
      minZoom={11}
      scrollWheelZoom
      className="h-full w-full"
      attributionControl
    >
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
        url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      {ordenados.map((r) => {
        const nivel = NIVEIS[r.nivel.codigo];
        const ativo = r.bairro.slug === selecionado;
        return (
          <CircleMarker
            key={r.bairro.slug}
            center={[r.bairro.latitude, r.bairro.longitude]}
            radius={ativo ? 14 : 8 + nivel.ordem * 2}
            pathOptions={{
              color: ativo ? "#10202f" : "#ffffff",
              weight: ativo ? 3 : 1.5,
              fillColor: nivel.cor,
              fillOpacity: 0.9,
            }}
            eventHandlers={{ click: () => aoSelecionar(r.bairro.slug) }}
          >
            <Tooltip direction="top" offset={[0, -6]}>
              <strong>{r.bairro.nome}</strong> · {nivel.rotulo}
            </Tooltip>
          </CircleMarker>
        );
      })}
    </MapContainer>
  );
}
