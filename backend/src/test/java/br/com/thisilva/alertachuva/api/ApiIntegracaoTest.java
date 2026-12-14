package br.com.thisilva.alertachuva.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import br.com.thisilva.alertachuva.bairro.Bairro;
import br.com.thisilva.alertachuva.clima.ClimaProvider;
import br.com.thisilva.alertachuva.clima.SerieHoraria;
import br.com.thisilva.alertachuva.config.WebConfig;
import br.com.thisilva.alertachuva.risco.MonitoramentoService;

/**
 * Sobe a aplicação inteira (Flyway + H2 + controllers) com uma fonte de clima falsa:
 * chove forte no Ibura há dias e o resto da cidade está seco.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegracaoTest {

	static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 14, 12, 0);

	@TestConfiguration
	static class Falsos {

		@Bean
		@Primary
		Clock relogioFixo() {
			return Clock.fixed(ZonedDateTime.of(AGORA.plusMinutes(5), WebConfig.FUSO_RECIFE).toInstant(),
					WebConfig.FUSO_RECIFE);
		}

		@Bean
		@Primary
		ClimaProvider climaFalso() {
			return new ClimaProvider() {
				@Override
				public Map<Long, SerieHoraria> chuvaPorBairro(List<Bairro> bairros) {
					Map<Long, SerieHoraria> m = new HashMap<>();
					for (Bairro b : bairros) {
						m.put(b.getId(), serieConstante(b.getSlug().equals("ibura") ? 2.5 : 0.0));
					}
					return m;
				}

				@Override
				public SerieHoraria mare() {
					return serieConstante(0.9);
				}
			};
		}

		static SerieHoraria serieConstante(double valor) {
			List<LocalDateTime> horas = new ArrayList<>();
			List<Double> valores = new ArrayList<>();
			for (int h = -72; h <= 48; h++) {
				horas.add(AGORA.plusHours(h));
				valores.add(valor);
			}
			return new SerieHoraria(horas, valores);
		}

	}

	@Autowired
	MockMvcTester mvc;

	@Autowired
	MonitoramentoService monitoramento;

	@Test
	void fluxoCompleto() {
		assertThat(mvc.get().uri("/api/bairros")).hasStatusOk()
			.bodyJson().extractingPath("$.length()").isEqualTo(36);

		assertThat(monitoramento.atualizar()).isTrue();

		// Ibura: (180 mm em 3 dias + 60 previstos) × 1,48 = 355 -> alerta máximo de deslizamento, e aparece em primeiro
		var painel = assertThat(mvc.get().uri("/api/risco")).hasStatusOk().bodyJson();
		painel.extractingPath("$.bairros[0].bairro.slug").isEqualTo("ibura");
		painel.extractingPath("$.bairros[0].nivel.codigo").isEqualTo("ALERTA_MAXIMO");
		painel.extractingPath("$.totalPorNivel.NORMAL").isEqualTo(35);
		painel.extractingPath("$.bairros[1].nivel.codigo").isEqualTo("NORMAL");

		var detalhe = assertThat(mvc.get().uri("/api/risco/ibura")).hasStatusOk().bodyJson();
		detalhe.extractingPath("$.atual.chuva72h").isEqualTo(180.0);
		detalhe.extractingPath("$.serie.length()").isEqualTo(48);
		detalhe.extractingPath("$.serie[0].mare").isEqualTo(0.9);
		detalhe.extractingPath("$.historico.length()").isEqualTo(1);

		assertThat(mvc.get().uri("/api/status")).hasStatusOk()
			.bodyJson().extractingPath("$.ultimoErro").isNull();
	}

	@Test
	void simulacaoDeTemporalPoeMorrosEPlaniciesEmAlerta() {
		var r = assertThat(mvc.get().uri("/api/simulacao?chuva3h=40&previsao6h=30&chuva72h=150&previsao24h=60&mare=1.4"))
			.hasStatusOk()
			.bodyJson();
		r.extractingPath("$.length()").isEqualTo(36);
		r.extractingPath("$[0].nivel.codigo").isEqualTo("ALERTA_MAXIMO");
		r.extractingPath("$[35].nivel.codigo").isEqualTo("ALERTA_MAXIMO");
	}

	@Test
	void simulacaoForaDoLimiteDa400() {
		assertThat(mvc.get().uri("/api/simulacao?chuva3h=-5")).hasStatus(400);
	}

	@Test
	void bairroInexistenteDa404() {
		assertThat(mvc.get().uri("/api/risco/atlantida")).hasStatus(404);
	}

}
