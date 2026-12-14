package br.com.thisilva.alertachuva.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configurações do monitoramento, lidas de "alerta.*" no application.properties.
 *
 * @param intervalo       de quanto em quanto tempo a previsão é buscada de novo
 * @param agendamentoAtivo liga/desliga a busca automática (desligada nos testes)
 * @param openMeteoUrl    URL da API de previsão (chuva)
 * @param marineUrl       URL da API marinha (maré)
 * @param mareLatitude    ponto no mar, em frente ao porto do Recife, usado para a maré
 * @param mareLongitude   idem
 * @param corsOrigens     origens liberadas para o frontend
 */
@ConfigurationProperties("alerta")
public record AlertaProperties(
		@DefaultValue("PT30M") Duration intervalo,
		@DefaultValue("true") boolean agendamentoAtivo,
		@DefaultValue("https://api.open-meteo.com/v1/forecast") String openMeteoUrl,
		@DefaultValue("https://marine-api.open-meteo.com/v1/marine") String marineUrl,
		@DefaultValue("-8.06") double mareLatitude,
		@DefaultValue("-34.85") double mareLongitude,
		@DefaultValue("http://localhost:3000") List<String> corsOrigens) {
}
