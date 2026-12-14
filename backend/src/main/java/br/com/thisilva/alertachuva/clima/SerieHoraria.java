package br.com.thisilva.alertachuva.clima;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Valores hora a hora, no horário do Recife. Para chuva, o valor da hora H é o total
 * (em mm) que caiu entre H-1 e H, como a Open-Meteo entrega.
 */
public record SerieHoraria(List<LocalDateTime> horas, List<Double> valores) {

	public SerieHoraria {
		if (horas.size() != valores.size()) {
			throw new IllegalArgumentException("horas e valores com tamanhos diferentes");
		}
		horas = List.copyOf(horas);
		// a Open-Meteo pode mandar null em horas sem dado: guardamos como 0
		valores = valores.stream().map(v -> v == null ? 0.0 : v).toList();
	}

	/** Soma dos valores com hora em (inicio, fim]. */
	public double somaEntre(LocalDateTime inicio, LocalDateTime fim) {
		double soma = 0;
		for (int i = 0; i < horas.size(); i++) {
			LocalDateTime h = horas.get(i);
			if (h.isAfter(inicio) && !h.isAfter(fim)) {
				soma += valores.get(i);
			}
		}
		return soma;
	}

	/** Maior valor com hora em (inicio, fim], ou null se não houver nenhuma hora no intervalo. */
	public Double maximoEntre(LocalDateTime inicio, LocalDateTime fim) {
		Double max = null;
		for (int i = 0; i < horas.size(); i++) {
			LocalDateTime h = horas.get(i);
			if (h.isAfter(inicio) && !h.isAfter(fim) && (max == null || valores.get(i) > max)) {
				max = valores.get(i);
			}
		}
		return max;
	}

	public static SerieHoraria vazia() {
		return new SerieHoraria(List.of(), List.of());
	}

}
