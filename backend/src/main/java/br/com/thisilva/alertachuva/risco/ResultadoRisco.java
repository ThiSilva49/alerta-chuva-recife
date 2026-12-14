package br.com.thisilva.alertachuva.risco;

import java.util.List;

public record ResultadoRisco(NivelRisco nivel, NivelRisco nivelAlagamento, NivelRisco nivelDeslizamento,
		double indiceAlagamento, double indiceDeslizamento, List<String> motivos) {
}
