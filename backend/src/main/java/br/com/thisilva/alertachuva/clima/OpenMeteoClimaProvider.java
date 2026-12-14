package br.com.thisilva.alertachuva.clima;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.annotation.JsonProperty;

import br.com.thisilva.alertachuva.bairro.Bairro;
import br.com.thisilva.alertachuva.config.AlertaProperties;

/**
 * Busca chuva e maré na Open-Meteo (gratuita, sem chave). Todos os pontos vão numa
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

	/**
	 * A grade da previsão tem uns 10 km, então bairros vizinhos caem no mesmo ponto e
	 * receberiam a mesma chuva de qualquer jeito. Arredondamos as coordenadas para 0,05°
	 * (cerca de 5 km, mais fino que a grade) e pedimos cada ponto uma vez só: a Open-Meteo
	 * conta cada coordenada como um pedido no limite diário.
	 */
	static double pontoDaGrade(double grau) {
		return Math.round(grau * 20) / 20.0;
	}

	record Ponto(double lat, double lon) {
	}

	@Override
	public Map<Long, SerieHoraria> chuvaPorBairro(List<Bairro> bairros) {
		if (bairros.isEmpty()) {
			return Map.of();
		}
		Map<Ponto, List<Bairro>> porPonto = new LinkedHashMap<>();
		for (Bairro b : bairros) {
			Ponto p = new Ponto(pontoDaGrade(b.getLatitude()), pontoDaGrade(b.getLongitude()));
			porPonto.computeIfAbsent(p, k -> new ArrayList<>()).add(b);
		}
		List<Ponto> pontos = new ArrayList<>(porPonto.keySet());

		String lats = pontos.stream().map(p -> String.valueOf(p.lat())).collect(Collectors.joining(","));
		String lons = pontos.stream().map(p -> String.valueOf(p.lon())).collect(Collectors.joining(","));
		String url = props.openMeteoUrl() + "?latitude={lat}&longitude={lon}&hourly=precipitation"
				+ "&past_days=3&forecast_days=2&timezone={tz}";

		List<Resposta> respostas;
		if (pontos.size() == 1) {
			// com uma coordenada só, a API devolve um objeto em vez de lista
			respostas = List.of(http.get().uri(url, lats, lons, FUSO).retrieve().body(Resposta.class));
		}
		else {
			respostas = List.of(http.get().uri(url, lats, lons, FUSO).retrieve().body(Resposta[].class));
		}
		if (respostas.size() != pontos.size()) {
			throw new IllegalStateException(
					"Open-Meteo devolveu " + respostas.size() + " pontos para " + pontos.size() + " pedidos");
		}

		Map<Long, SerieHoraria> porBairro = new HashMap<>();
		for (int i = 0; i < pontos.size(); i++) {
			Horario h = respostas.get(i).hourly();
			SerieHoraria serie = serie(h.time(), h.precipitation());
			for (Bairro b : porPonto.get(pontos.get(i))) {
				porBairro.put(b.getId(), serie);
			}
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
