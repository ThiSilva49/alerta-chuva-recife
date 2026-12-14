package br.com.thisilva.alertachuva.clima;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import br.com.thisilva.alertachuva.bairro.Bairro;
import br.com.thisilva.alertachuva.bairro.Terreno;
import br.com.thisilva.alertachuva.config.AlertaProperties;

class OpenMeteoClimaProviderTest {

	private MockRestServiceServer servidor;

	private OpenMeteoClimaProvider provider;

	@BeforeEach
	void preparar() {
		RestClient.Builder builder = RestClient.builder();
		servidor = MockRestServiceServer.bindTo(builder).build();
		AlertaProperties props = new AlertaProperties(Duration.ofMinutes(30), false, "http://chuva.teste/v1/forecast",
				"http://mar.teste/v1/marine", -8.06, -34.85, List.of());
		provider = new OpenMeteoClimaProvider(builder, props);
	}

	private static Bairro bairro(long id, String slug, double lat, double lon) {
		Bairro b = new Bairro(slug, slug, 1, Terreno.PLANICIE, lat, lon, 0.5, 0);
		ReflectionTestUtils.setField(b, "id", id);
		return b;
	}

	@Test
	void buscaTodosOsBairrosNumaChamadaSoEMantemAOrdem() {
		servidor.expect(requestTo(org.hamcrest.Matchers.startsWith("http://chuva.teste/v1/forecast")))
			.andExpect(queryParam("latitude", "-8.05%2C-8.1"))
			.andExpect(queryParam("longitude", "-34.9%2C-34.95"))
			.andExpect(queryParam("hourly", "precipitation"))
			.andRespond(withSuccess("""
					[
					 {"hourly":{"time":["2026-12-14T00:00","2026-12-14T01:00"],"precipitation":[0.5,2.0]}},
					 {"hourly":{"time":["2026-12-14T00:00","2026-12-14T01:00"],"precipitation":[7.1,null]}}
					]
					""", MediaType.APPLICATION_JSON));

		Map<Long, SerieHoraria> r = provider
			.chuvaPorBairro(List.of(bairro(10, "torre", -8.05, -34.9), bairro(20, "ibura", -8.12, -34.94)));

		assertThat(r.get(10L).valores()).containsExactly(0.5, 2.0);
		assertThat(r.get(20L).valores()).containsExactly(7.1, 0.0);
		assertThat(r.get(20L).horas()).first().isEqualTo(LocalDateTime.of(2026, 12, 14, 0, 0));
		servidor.verify();
	}

	@Test
	void bairrosVizinhosDividemOMesmoPontoDaGrade() {
		// Torre e Madalena caem no mesmo ponto (-8.05, -34.9): um pedido só, mesma série para os dois
		servidor.expect(requestTo(org.hamcrest.Matchers.startsWith("http://chuva.teste/")))
			.andExpect(queryParam("latitude", "-8.05"))
			.andExpect(queryParam("longitude", "-34.9"))
			.andRespond(withSuccess("""
					{"hourly":{"time":["2026-12-14T00:00"],"precipitation":[4.0]}}
					""", MediaType.APPLICATION_JSON));

		Map<Long, SerieHoraria> r = provider
			.chuvaPorBairro(List.of(bairro(1, "torre", -8.047, -34.912), bairro(2, "madalena", -8.054, -34.906)));

		assertThat(r.get(1L).valores()).containsExactly(4.0);
		assertThat(r.get(2L).valores()).containsExactly(4.0);
		servidor.verify();
	}

	@Test
	void umBairroSoVemComoObjetoEnaoLista() {
		servidor.expect(requestTo(org.hamcrest.Matchers.startsWith("http://chuva.teste/")))
			.andRespond(withSuccess("""
					{"hourly":{"time":["2026-12-14T00:00"],"precipitation":[3.3]}}
					""", MediaType.APPLICATION_JSON));

		Map<Long, SerieHoraria> r = provider.chuvaPorBairro(List.of(bairro(1, "pina", -8.09, -34.88)));

		assertThat(r.get(1L).valores()).containsExactly(3.3);
	}

	@Test
	void leAlturaDoMar() {
		servidor.expect(requestTo(org.hamcrest.Matchers.startsWith("http://mar.teste/v1/marine")))
			.andExpect(queryParam("hourly", "sea_level_height_msl"))
			.andRespond(withSuccess("""
					{"hourly":{"time":["2026-12-14T00:00","2026-12-14T01:00"],"sea_level_height_msl":[-0.4,1.1]}}
					""", MediaType.APPLICATION_JSON));

		SerieHoraria mare = provider.mare();

		assertThat(mare.valores()).containsExactly(-0.4, 1.1);
	}

}
