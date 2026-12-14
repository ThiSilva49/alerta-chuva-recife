"use client";

import { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";

/**
 * Passo a passo sobre o painel: escurece a tela, recorta a parte explicada
 * e desenha uma seta do cartão até ela. Pode ser pulado a qualquer momento
 * (botão ou tecla Esc) e reaberto pelo botão "Como funciona".
 */

export interface PassoTutorial {
  /** valor de data-tour do elemento destacado; sem alvo, o cartão fica no centro */
  alvo?: string;
  titulo: string;
  texto: React.ReactNode;
  /** chamado ao entrar no passo (ex.: trocar para o modo Simular) */
  aoEntrar?: () => void;
}

interface Props {
  passos: PassoTutorial[];
  aoFechar: () => void;
}

type Caixa = { x: number; y: number; w: number; h: number };

const FOLGA = 8; // espaço entre o elemento e o recorte
const DISTANCIA = 72; // espaço entre o recorte e o cartão, onde passa a seta
const LARGURA_CARTAO = 320;
const MARGEM = 16;

/**
 * Em tela estreita (o layout empilha abaixo de 1024 px), um alvo mais alto que boa
 * parte da tela (a lista de bairros, o simulador) é destacado só pelo começo:
 * sobra espaço escuro para o cartão e a seta logo abaixo.
 */
function alvoAlto(r: DOMRect) {
  return window.innerWidth < 1024 && r.height > window.innerHeight * 0.6;
}
const ALTURA_RECORTE_ALTO = 0.42; // fração da altura da tela

function caixaDo(alvo: string | undefined): Caixa | null {
  if (!alvo) return null;
  const el = document.querySelector<HTMLElement>(`[data-tour="${alvo}"]`);
  if (!el) return null;
  const r = el.getBoundingClientRect();
  if (r.width === 0 && r.height === 0) return null;
  // limita à tela: um alvo maior que a janela não deve empurrar o recorte para fora
  const x = Math.max(r.left - FOLGA, 4);
  const y = Math.max(r.top - FOLGA, 4);
  const w = Math.min(r.right + FOLGA, window.innerWidth - 4) - x;
  const fundo = alvoAlto(r) ? r.top + window.innerHeight * ALTURA_RECORTE_ALTO : r.bottom + FOLGA;
  const h = Math.min(fundo, window.innerHeight - 4) - y;
  if (h < 24) return null; // fora da tela: espera a rolagem trazer o alvo
  return { x, y, w, h };
}

const iguais = (a: Caixa | null, b: Caixa | null) =>
  a === b || (!!a && !!b && Math.abs(a.x - b.x) < 0.5 && Math.abs(a.y - b.y) < 0.5 && Math.abs(a.w - b.w) < 0.5 && Math.abs(a.h - b.h) < 0.5);

/** Põe o cartão do lado do alvo com mais espaço; se não couber em nenhum, por cima dele. */
function posicionarCartao(alvo: Caixa | null, w: number, h: number, vw: number, vh: number): Caixa & { sobre: boolean } {
  const larg = Math.min(w, vw - 2 * MARGEM);
  if (!alvo) return { x: (vw - larg) / 2, y: Math.max((vh - h) / 2, MARGEM), w: larg, h, sobre: false };

  const meioY = alvo.y + alvo.h / 2 - h / 2;
  const meioX = alvo.x + alvo.w / 2 - larg / 2;
  const opcoes = [
    { cabe: vw - (alvo.x + alvo.w) >= larg + DISTANCIA + MARGEM, x: alvo.x + alvo.w + DISTANCIA, y: meioY },
    { cabe: alvo.x >= larg + DISTANCIA + MARGEM, x: alvo.x - DISTANCIA - larg, y: meioY },
    { cabe: vh - (alvo.y + alvo.h) >= h + DISTANCIA + MARGEM, x: meioX, y: alvo.y + alvo.h + DISTANCIA },
    { cabe: alvo.y >= h + DISTANCIA + MARGEM, x: meioX, y: alvo.y - DISTANCIA - h },
  ];
  const escolhida = opcoes.find((o) => o.cabe);
  const limitar = (v: number, max: number) => Math.min(Math.max(v, MARGEM), Math.max(max, MARGEM));
  if (escolhida) {
    return { x: limitar(escolhida.x, vw - larg - MARGEM), y: limitar(escolhida.y, vh - h - MARGEM), w: larg, h, sobre: false };
  }
  // alvo ocupa quase a tela toda (o mapa no celular, por exemplo)
  return { x: (vw - larg) / 2, y: limitar(alvo.y + alvo.h - h - 24, vh - h - MARGEM), w: larg, h, sobre: true };
}

const limitarA = (v: number, min: number, max: number) => Math.min(Math.max(v, min), max);

/** Seta curva do cartão até a borda do alvo. */
function caminhoSeta(cartao: Caixa, alvo: Caixa) {
  const centroCartao = { x: cartao.x + cartao.w / 2, y: cartao.y + cartao.h / 2 };
  // ponto da borda do alvo mais perto do cartão
  const fim = {
    x: limitarA(centroCartao.x, alvo.x + 12, alvo.x + alvo.w - 12),
    y: limitarA(centroCartao.y, alvo.y + 12, alvo.y + alvo.h - 12),
  };
  // ponto da borda do cartão mais perto desse fim
  const inicio = {
    x: limitarA(fim.x, cartao.x + 24, cartao.x + cartao.w - 24),
    y: limitarA(fim.y, cartao.y + 20, cartao.y + cartao.h - 20),
  };
  const dx = fim.x - inicio.x;
  const dy = fim.y - inicio.y;
  const dist = Math.hypot(dx, dy);
  if (dist < 24) return null;
  // recua a ponta para não encostar no recorte, e afasta a saída do cartão
  const ux = dx / dist;
  const uy = dy / dist;
  const a = { x: inicio.x + ux * 10, y: inicio.y + uy * 10 };
  const b = { x: fim.x - ux * 6, y: fim.y - uy * 6 };
  // controle deslocado para o lado: a seta sai curvada
  const curva = Math.min(dist * 0.25, 60);
  const c = { x: (a.x + b.x) / 2 - uy * curva, y: (a.y + b.y) / 2 + ux * curva };
  // ponta: triângulo na direção da tangente no fim da curva (de c para b)
  const tx = b.x - c.x;
  const ty = b.y - c.y;
  const tl = Math.hypot(tx, ty) || 1;
  const px = tx / tl;
  const py = ty / tl;
  const ponta = [
    [b.x + px * 4, b.y + py * 4],
    [b.x - px * 10 - py * 7, b.y - py * 10 + px * 7],
    [b.x - px * 10 + py * 7, b.y - py * 10 - px * 7],
  ]
    .map((p) => p.join(","))
    .join(" ");
  return { d: `M ${a.x} ${a.y} Q ${c.x} ${c.y} ${b.x} ${b.y}`, ponta };
}

/** Montado só enquanto aberto: cada abertura começa do primeiro passo. */
export default function Tutorial({ passos, aoFechar }: Props) {
  const [indice, setIndice] = useState(0);
  const [alvo, setAlvo] = useState<Caixa | null>(null);
  const [tela, setTela] = useState({ w: 0, h: 0 });
  const [alturaCartao, setAlturaCartao] = useState(220);
  const cartaoRef = useRef<HTMLDivElement>(null);
  const proximoRef = useRef<HTMLButtonElement>(null);

  const passo = passos[indice];
  const ultimo = indice === passos.length - 1;

  // ao entrar num passo: ação dele e rolagem até o alvo
  useEffect(() => {
    if (!passo) return;
    passo.aoEntrar?.();
    const t = setTimeout(() => {
      if (!passo.alvo) return;
      const el = document.querySelector<HTMLElement>(`[data-tour="${passo.alvo}"]`);
      if (!el) return;
      // alvo alto: o começo dele no topo da tela; os outros, só o necessário para aparecer
      el.scrollIntoView({ block: alvoAlto(el.getBoundingClientRect()) ? "start" : "nearest", behavior: "smooth" });
    }, 60);
    return () => clearTimeout(t);
  }, [passo]);

  // acompanha posição do alvo e tamanho da tela (rolagem, layout que muda, mapa carregando)
  useEffect(() => {
    let quadro = 0;
    const medir = () => {
      setTela((t) => (t.w === window.innerWidth && t.h === window.innerHeight ? t : { w: window.innerWidth, h: window.innerHeight }));
      const nova = caixaDo(passo?.alvo);
      setAlvo((atual) => (iguais(atual, nova) ? atual : nova));
      quadro = requestAnimationFrame(medir);
    };
    medir();
    return () => cancelAnimationFrame(quadro);
  }, [passo]);

  useLayoutEffect(() => {
    if (cartaoRef.current) setAlturaCartao(cartaoRef.current.offsetHeight);
  }, [indice, tela.w]);

  const avancar = useCallback(() => (ultimo ? aoFechar() : setIndice((i) => i + 1)), [ultimo, aoFechar]);
  const voltar = useCallback(() => setIndice((i) => Math.max(i - 1, 0)), []);

  // teclado: Esc pula, setas navegam
  useEffect(() => {
    const tecla = (e: KeyboardEvent) => {
      if (e.key === "Escape") aoFechar();
      else if (e.key === "ArrowRight") avancar();
      else if (e.key === "ArrowLeft") voltar();
    };
    window.addEventListener("keydown", tecla);
    return () => window.removeEventListener("keydown", tecla);
  }, [aoFechar, avancar, voltar]);

  useEffect(() => {
    proximoRef.current?.focus({ preventScroll: true });
  }, [indice]);

  if (!passo || tela.w === 0) return null;

  const cartao = posicionarCartao(alvo, LARGURA_CARTAO, alturaCartao, tela.w, tela.h);
  const seta = alvo && !cartao.sobre ? caminhoSeta(cartao, alvo) : null;

  return (
    <div className="fixed inset-0 z-[2000]" role="dialog" aria-modal="true" aria-labelledby="tutorial-titulo">
      {/* fundo escuro (bloqueia cliques na página); com alvo, o escuro vem da sombra do recorte */}
      <div
        className="absolute inset-0 transition-colors duration-300"
        style={{ background: alvo ? "transparent" : "rgba(3, 6, 10, 0.92)" }}
        aria-hidden
      />
      {alvo && (
        <div
          className="pointer-events-none absolute rounded-xl ring-2 ring-white/90 transition-all duration-300 ease-out"
          style={{
            left: alvo.x,
            top: alvo.y,
            width: alvo.w,
            height: alvo.h,
            boxShadow: "0 0 0 9999px rgba(3, 6, 10, 0.88), 0 0 24px 4px rgba(255, 255, 255, 0.25)",
          }}
          aria-hidden
        />
      )}

      {seta && (
        <svg key={`seta-${indice}`} className="pointer-events-none absolute inset-0 h-full w-full" aria-hidden>
          <path d={seta.d} pathLength={1} fill="none" stroke="#ffd166" strokeWidth={3} strokeLinecap="round" className="tutorial-seta" />
          <polygon points={seta.ponta} fill="#ffd166" className="tutorial-ponta" />
        </svg>
      )}

      <div
        ref={cartaoRef}
        key={`cartao-${indice}`}
        className="tutorial-cartao absolute rounded-2xl bg-white p-5 text-tinta shadow-2xl transition-[left,top] duration-300 ease-out"
        style={{ left: cartao.x, top: cartao.y, width: cartao.w }}
      >
        <div className="mb-1 flex items-center justify-between gap-3">
          <span className="font-mono text-xs font-semibold tracking-wide text-mar">
            {indice + 1} de {passos.length}
          </span>
          <button onClick={aoFechar} className="text-xs font-medium text-tinta-suave underline-offset-2 hover:text-tinta hover:underline">
            Pular tutorial
          </button>
        </div>
        <h2 id="tutorial-titulo" className="font-titulo text-lg font-bold leading-snug">
          {passo.titulo}
        </h2>
        <div className="mt-2 space-y-2 text-sm leading-relaxed text-tinta-suave">{passo.texto}</div>

        <div className="mt-4 flex items-center justify-between gap-3">
          <div className="flex gap-1" aria-hidden>
            {passos.map((_, i) => (
              <span
                key={i}
                className={`h-1.5 rounded-full transition-all ${i === indice ? "w-5 bg-mar" : "w-1.5 bg-linha"}`}
              />
            ))}
          </div>
          <div className="flex gap-2">
            {indice > 0 && (
              <button onClick={voltar} className="whitespace-nowrap rounded-lg px-2.5 py-1.5 text-sm font-medium text-tinta-suave hover:bg-papel hover:text-tinta">
                Voltar
              </button>
            )}
            <button
              ref={proximoRef}
              onClick={avancar}
              className="whitespace-nowrap rounded-lg bg-mar px-4 py-1.5 text-sm font-semibold text-white shadow-sm hover:brightness-110"
            >
              {ultimo ? "Começar" : "Próximo"}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
