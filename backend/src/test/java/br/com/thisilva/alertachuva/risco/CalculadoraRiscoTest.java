package br.com.thisilva.alertachuva.risco;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.thisilva.alertachuva.bairro.Bairro;
import br.com.thisilva.alertachuva.bairro.Terreno;
import br.com.thisilva.alertachuva.clima.SerieHoraria;

class CalculadoraRiscoTest {

	private final CalculadoraRisco calc = new CalculadoraRisco();

	private static final Bairro AFOGADOS = new Bairro("afogados", "Afogados", 5, Terreno.PLANICIE, -8.08, -34.91, 0.9, 0);

	private static final Bairro PINA = new Bairro("pina", "Pina", 6, Terreno.ORLA, -8.09, -34.88, 0.7, 0);

	private static final Bairro IBURA = new Bairro("ibura", "Ibura", 6, Terreno.MORRO, -8.12, -34.94, 0.3, 0.9);

	private static Indicadores ind(double chuva3h, double chuva24h, double chuva72h, double prev6h, double prev24h,
			Double mare) {
		return new Indicadores(chuva3h, chuva24h, chuva72h, prev6h, prev24h, mare);
	}

	@Test
	void diaSecoEhNormal() {
		ResultadoRisco r = calc.calcular(IBURA, ind(0, 0, 2, 0, 1, 0.9));
		assertThat(r.nivel()).isEqualTo(NivelRisco.NORMAL);
		assertThat(r.motivos()).isEmpty();
	}

	@Test
	void chuvaForteEmPlanicieDaAlertaDeAlagamento() {
		// 15 + 12 = 27 mm em 9 h; fator terreno 1,28; sem maré -> 34,56 + 20% de 15 = 37,6 = alerta
		ResultadoRisco r = calc.calcular(AFOGADOS, ind(15, 15, 15, 12, 12, null));
		assertThat(r.nivelAlagamento()).isEqualTo(NivelRisco.ALERTA);
		assertThat(r.nivelDeslizamento()).isEqualTo(NivelRisco.NORMAL);
		assertThat(r.indiceAlagamento()).isEqualTo(37.6);
		assertThat(r.motivos()).anyMatch(m -> m.contains("15 mm nas últimas 3 horas"));
	}

	@Test
	void mareAltaAgravaAlagamentoNaOrla() {
		Indicadores semMare = ind(12, 12, 12, 10, 10, 0.2);
		Indicadores mareAlta = ind(12, 12, 12, 10, 10, 1.4);
		ResultadoRisco antes = calc.calcular(PINA, semMare);
		ResultadoRisco depois = calc.calcular(PINA, mareAlta);

		assertThat(depois.indiceAlagamento()).isGreaterThan(antes.indiceAlagamento());
		assertThat(antes.nivel()).isEqualTo(NivelRisco.ATENCAO);
		assertThat(depois.nivel()).isEqualTo(NivelRisco.ALERTA);
		assertThat(depois.motivos()).anyMatch(m -> m.startsWith("Maré alta"));
	}

	@Test
	void mareNaoInfluenciaMorro() {
		assertThat(CalculadoraRisco.fatorMare(Terreno.MORRO, 2.0)).isEqualTo(1.0);
		assertThat(CalculadoraRisco.fatorMare(Terreno.ORLA, null)).isEqualTo(1.0);
		assertThat(CalculadoraRisco.fatorMare(Terreno.ORLA, 0.5)).isEqualTo(1.0);
		assertThat(CalculadoraRisco.fatorMare(Terreno.ORLA, 1.3)).isEqualTo(1.5);
		assertThat(CalculadoraRisco.fatorMare(Terreno.ORLA, 3.0)).isEqualTo(1.5);
	}

	@Test
	void chuvaDeVariosDiasEmEncostaDaAlertaDeDeslizamento() {
		// (90 + 30) × (0,4 + 1,08) = 177,6 -> alerta máximo (a partir de 160)
		ResultadoRisco r = calc.calcular(IBURA, ind(2, 30, 90, 4, 30, null));
		assertThat(r.nivelDeslizamento()).isEqualTo(NivelRisco.ALERTA_MAXIMO);
		assertThat(r.nivel()).isEqualTo(NivelRisco.ALERTA_MAXIMO);
		assertThat(r.motivos()).anyMatch(m -> m.startsWith("Solo encharcado"));
	}

	@Test
	void bairroSemEncostaNuncaTemDeslizamento() {
		ResultadoRisco r = calc.calcular(AFOGADOS, ind(0, 50, 200, 0, 80, null));
		assertThat(r.indiceDeslizamento()).isZero();
		assertThat(r.nivelDeslizamento()).isEqualTo(NivelRisco.NORMAL);
	}

	@Test
	void faixasSaoInclusivasNoLimite() {
		assertThat(CalculadoraRisco.nivel(14.99, CalculadoraRisco.FAIXAS_ALAGAMENTO)).isEqualTo(NivelRisco.NORMAL);
		assertThat(CalculadoraRisco.nivel(15, CalculadoraRisco.FAIXAS_ALAGAMENTO)).isEqualTo(NivelRisco.ATENCAO);
		assertThat(CalculadoraRisco.nivel(35, CalculadoraRisco.FAIXAS_ALAGAMENTO)).isEqualTo(NivelRisco.ALERTA);
		assertThat(CalculadoraRisco.nivel(60, CalculadoraRisco.FAIXAS_ALAGAMENTO))
			.isEqualTo(NivelRisco.ALERTA_MAXIMO);
	}

	@Test
	void indicadoresSaoTiradosDaSerieNoHorarioCerto() {
		LocalDateTime agora = LocalDateTime.of(2026, 12, 14, 12, 0);
		List<LocalDateTime> horas = new ArrayList<>();
		List<Double> chuva = new ArrayList<>();
		for (int h = -80; h <= 30; h++) {
			horas.add(agora.plusHours(h));
			chuva.add(1.0); // 1 mm por hora, o tempo todo
		}
		SerieHoraria serie = new SerieHoraria(horas, chuva);
		SerieHoraria mare = new SerieHoraria(List.of(agora.plusHours(2), agora.plusHours(7)), List.of(0.8, 1.6));

		Indicadores i = Indicadores.de(serie, mare, agora);

		assertThat(i.chuva3h()).isEqualTo(3);
		assertThat(i.chuva24h()).isEqualTo(24);
		assertThat(i.chuva72h()).isEqualTo(72);
		assertThat(i.previsao6h()).isEqualTo(6);
		assertThat(i.previsao24h()).isEqualTo(24);
		assertThat(i.mareMax6h()).isEqualTo(0.8); // a de 7 h à frente fica de fora
	}

}
