// Repassa consultas da API (Render) para a Open-Meteo saindo pela Vercel.
// No Render grátis o IP de saída é compartilhado e a cota diária da Open-Meteo
// costuma estar esgotada; pela Vercel a consulta sai por outro endereço.
// Só os parâmetros que a API usa passam adiante, para não virar um proxy aberto.

const PERMITIDOS = ["latitude", "longitude", "hourly", "past_days", "forecast_days", "timezone"];

export async function repassar(request: Request, destino: string): Promise<Response> {
  const entrada = new URL(request.url).searchParams;
  const saida = new URLSearchParams();
  for (const chave of PERMITIDOS) {
    const valor = entrada.get(chave);
    if (valor !== null) saida.set(chave, valor);
  }
  if (!saida.has("latitude") || !saida.has("longitude")) {
    return Response.json({ error: true, reason: "latitude e longitude são obrigatórias" }, { status: 400 });
  }

  const resposta = await fetch(`${destino}?${saida}`, { cache: "no-store" });
  return new Response(await resposta.text(), {
    status: resposta.status,
    headers: { "content-type": resposta.headers.get("content-type") ?? "application/json" },
  });
}
