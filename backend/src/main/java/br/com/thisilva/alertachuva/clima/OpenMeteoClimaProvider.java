package br.com.thisilva.alertachuva.clima;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.annotation.JsonProperty;

import br.com.thisilva.alertachuva.bairro.Bairro;
import br.com.thisilva.alertachuva.config.AlertaProperties;

/**
 * Busca chuva e maré na Open-Meteo (gratuita, sem chave). Todos os bairros vão numa
 * única chamada: a API aceita várias coordenadas separadas por vírgula e devolve uma
 * lista na mesma ordem.
 */
@Component
public class OpenMeteoClimaProvider implements ClimaProvider {

	private static final String FUSO = "America/Recife";

	private final RestClient http;

	private final AlertaProperties props;

	public OpenMeteoClimaProvider(RestClient.Builder builder, AlertaProperties props) {
		this.http = builder.build();
		this.props = props;
	}

	record Horario(List<String> time, List<Double> precipitation,
			@JsonProperty("sea_level_height_msl") List<Double> nivelMar) {
	}

	record Resposta(Horario hourly) {
	}

	@Override
	public Map<Long, SerieHoraria> chuvaPorBairro(List<Bairro> bairros) {
		if (bairros.isEmpty()) {
			return Map.of();
		}
		String lats = bairros.stream().map(b -> String.valueOf(b.getLatitude())).collect(Collectors.joining(","));
		String lons = bairros.stream().map(b -> String.valueOf(b.getLongitude())).collect(Collectors.joining(","));
		String url = props.openMeteoUrl() + "?latitude={lat}&longitude={lon}&hourly=precipitation"
				+ "&past_days=3&forecast_days=2&timezone={tz}";

		List<Resposta> respostas;
		if (bairros.size() == 1) {
			// com uma coordenada só, a API devolve um objeto em vez de lista
			respostas = List.of(http.get().uri(url, lats, lons, FUSO).retrieve().body(Resposta.class));
		}
		else {
			respostas = List.of(http.get().uri(url, lats, lons, FUSO).retrieve().body(Resposta[].class));
		}
		if (respostas.size() != bairros.size()) {
			throw new IllegalStateException(
					"Open-Meteo devolveu " + respostas.size() + " pontos para " + bairros.size() + " bairros");
		}

		Map<Long, SerieHoraria> porBairro = new HashMap<>();
		for (int i = 0; i < bairros.size(); i++) {
			Horario h = respostas.get(i).hourly();
			porBairro.put(bairros.get(i).getId(), serie(h.time(), h.precipitation()));
		}
		return porBairro;
	}

	@Override
	public SerieHoraria mare() {
		String url = props.marineUrl() + "?latitude={lat}&longitude={lon}&hourly=sea_level_height_msl"
				+ "&past_days=1&forecast_days=2&timezone={tz}";
		Resposta r = http.get()
			.uri(url, props.mareLatitude(), props.mareLongitude(), FUSO)
			.retrieve()
			.body(Resposta.class);
		if (r == null || r.hourly() == null || r.hourly().nivelMar() == null) {
			return SerieHoraria.vazia();
		}
		return serie(r.hourly().time(), r.hourly().nivelMar());
	}

	private static SerieHoraria serie(List<String> horas, List<Double> valores) {
		return new SerieHoraria(horas.stream().map(LocalDateTime::parse).toList(), valores);
	}

}
