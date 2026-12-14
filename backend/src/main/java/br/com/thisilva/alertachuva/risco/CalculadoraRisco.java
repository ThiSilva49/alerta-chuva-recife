package br.com.thisilva.alertachuva.risco;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import br.com.thisilva.alertachuva.bairro.Bairro;
import br.com.thisilva.alertachuva.bairro.Terreno;

/**
 * Transforma chuva, maré e características do bairro em um nível de risco.
 *
 * <p>É uma heurística própria do projeto, inspirada em como a Defesa Civil do Recife
 * descreve os eventos (chuva forte em poucas horas + maré alta = alagamento; chuva
 * acumulada de vários dias em encosta = deslizamento). Não substitui os alertas oficiais.
 *
 * <p><b>Alagamento</b>: índice = (chuva últimas 3h + prevista próximas 6h) × fator maré
 * × fator terreno + 20% da chuva das últimas 24h (solo e canais já cheios).
 * <ul>
 * <li>fator maré: 1,0 com maré até 0,5 m acima do nível médio, subindo até 1,5 com 1,3 m
 * ou mais (na orla e na planície a maré alta impede a água de escoar);</li>
 * <li>fator terreno: 0,2 + 1,2 × suscetibilidade, ou seja, de 0,2 (bairro que não alaga) a 1,4 (bairro que alaga sempre).</li>
 * </ul>
 * Faixas: abaixo de 15 normal, 15 atenção, 35 alerta, 60 alerta máximo.
 *
 * <p><b>Deslizamento</b>: só existe onde há encosta (suscetibilidade &gt; 0). Índice =
 * (chuva últimos 3 dias + prevista próximas 24h) × (0,4 + 1,2 × suscetibilidade).
 * Faixas: abaixo de 50 normal, 50 atenção, 100 alerta, 160 alerta máximo.
 */
@Component
public class CalculadoraRisco {

	static final double[] FAIXAS_ALAGAMENTO = { 15, 35, 60 };

	static final double[] FAIXAS_DESLIZAMENTO = { 50, 100, 160 };

	public ResultadoRisco calcular(Bairro bairro, Indicadores ind) {
		List<String> motivos = new ArrayList<>();

		double chuvaCurta = ind.chuva3h() + ind.previsao6h();
		double fatorMare = fatorMare(bairro.getTerreno(), ind.mareMax6h());
		double fatorTerreno = 0.2 + 1.2 * bairro.getSuscAlagamento();
		double indiceAlag = chuvaCurta * fatorMare * fatorTerreno + 0.2 * ind.chuva24h();
		NivelRisco nivelAlag = nivel(indiceAlag, FAIXAS_ALAGAMENTO);

		double indiceDesl = 0;
		NivelRisco nivelDesl = NivelRisco.NORMAL;
		if (bairro.getSuscDeslizamento() > 0) {
			indiceDesl = (ind.chuva72h() + ind.previsao24h()) * (0.4 + 1.2 * bairro.getSuscDeslizamento());
			nivelDesl = nivel(indiceDesl, FAIXAS_DESLIZAMENTO);
		}

		if (ind.chuva3h() >= 10) {
			motivos.add(fmt("Choveu %.0f mm nas últimas 3 horas", ind.chuva3h()));
		}
		if (ind.previsao6h() >= 10) {
			motivos.add(fmt("Previsão de %.0f mm nas próximas 6 horas", ind.previsao6h()));
		}
		if (fatorMare > 1.15 && chuvaCurta >= 5) {
			motivos.add(fmt("Maré alta (%.1f m acima do nível médio) dificulta o escoamento", ind.mareMax6h()));
		}
		if (nivelDesl != NivelRisco.NORMAL) {
			motivos.add(fmt("Solo encharcado na encosta: %.0f mm em 3 dias + %.0f mm previstos em 24 h",
					ind.chuva72h(), ind.previsao24h()));
		}
		if (motivos.isEmpty() && nivelAlag != NivelRisco.NORMAL) {
			motivos.add(fmt("Chuva acumulada de %.0f mm nas últimas 24 horas", ind.chuva24h()));
		}

		return new ResultadoRisco(NivelRisco.maior(nivelAlag, nivelDesl), nivelAlag, nivelDesl,
				arredonda(indiceAlag), arredonda(indiceDesl), List.copyOf(motivos));
	}

	static double fatorMare(Terreno terreno, Double mare) {
		if (mare == null || terreno == Terreno.MORRO) {
			return 1.0;
		}
		double excesso = Math.clamp((mare - 0.5) / 0.8, 0.0, 1.0);
		return 1.0 + 0.5 * excesso;
	}

	static NivelRisco nivel(double indice, double[] faixas) {
		if (indice >= faixas[2]) return NivelRisco.ALERTA_MAXIMO;
		if (indice >= faixas[1]) return NivelRisco.ALERTA;
		if (indice >= faixas[0]) return NivelRisco.ATENCAO;
		return NivelRisco.NORMAL;
	}

	private static double arredonda(double v) {
		return Math.round(v * 10) / 10.0;
	}

	private static String fmt(String modelo, Object... args) {
		return String.format(Locale.forLanguageTag("pt-BR"), modelo, args);
	}

}
