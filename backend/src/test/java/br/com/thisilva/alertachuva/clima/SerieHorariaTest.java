package br.com.thisilva.alertachuva.clima;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class SerieHorariaTest {

	private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 14, 0, 0);

	static SerieHoraria serie(Double... valores) {
		List<LocalDateTime> horas = new ArrayList<>();
		for (int i = 0; i < valores.length; i++) {
			horas.add(INICIO.plusHours(i));
		}
		return new SerieHoraria(horas, Arrays.asList(valores));
	}

	@Test
	void somaIgnoraInicioEIncluiFim() {
		SerieHoraria s = serie(1.0, 2.0, 3.0, 4.0);
		// (00h, 02h] = horas 01h e 02h
		assertThat(s.somaEntre(INICIO, INICIO.plusHours(2))).isEqualTo(5.0);
	}

	@Test
	void valorNuloViraZero() {
		SerieHoraria s = serie(1.0, null, 3.0);
		assertThat(s.somaEntre(INICIO.minusHours(1), INICIO.plusHours(2))).isEqualTo(4.0);
	}

	@Test
	void maximoSemHorasNoIntervaloEhNulo() {
		SerieHoraria s = serie(0.4, 1.2, 0.9);
		assertThat(s.maximoEntre(INICIO, INICIO.plusHours(2))).isEqualTo(1.2);
		assertThat(s.maximoEntre(INICIO.plusHours(5), INICIO.plusHours(8))).isNull();
	}

	@Test
	void tamanhosDiferentesSaoRecusados() {
		assertThatThrownBy(() -> new SerieHoraria(List.of(INICIO), List.of(1.0, 2.0)))
			.isInstanceOf(IllegalArgumentException.class);
	}

}
