package br.com.thisilva.alertachuva.risco;

import java.time.LocalDateTime;

import br.com.thisilva.alertachuva.clima.SerieHoraria;

/**
 * Os números que entram no cálculo de risco de um bairro, todos em mm (chuva) ou m (maré).
 *
 * @param chuva3h     chuva que caiu nas últimas 3 horas
 * @param chuva24h    chuva das últimas 24 horas
 * @param chuva72h    chuva dos últimos 3 dias (encharca o solo dos morros)
 * @param previsao6h  chuva prevista para as próximas 6 horas
 * @param previsao24h chuva prevista para as próximas 24 horas
 * @param mareMax6h   maré mais alta das próximas 6 horas, em relação ao nível médio; null se sem dado
 */
public record Indicadores(double chuva3h, double chuva24h, double chuva72h, double previsao6h, double previsao24h,
		Double mareMax6h) {

	public static Indicadores de(SerieHoraria chuva, SerieHoraria mare, LocalDateTime agora) {
		return new Indicadores(
				chuva.somaEntre(agora.minusHours(3), agora),
				chuva.somaEntre(agora.minusHours(24), agora),
				chuva.somaEntre(agora.minusHours(72), agora),
				chuva.somaEntre(agora, agora.plusHours(6)),
				chuva.somaEntre(agora, agora.plusHours(24)),
				mare.maximoEntre(agora, agora.plusHours(6)));
	}

}
