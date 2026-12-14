package br.com.thisilva.alertachuva.api;

import java.util.Comparator;
import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.thisilva.alertachuva.api.Dtos.BairroDto;
import br.com.thisilva.alertachuva.api.Dtos.NivelDto;
import br.com.thisilva.alertachuva.bairro.BairroRepository;
import br.com.thisilva.alertachuva.risco.CalculadoraRisco;
import br.com.thisilva.alertachuva.risco.Indicadores;
import br.com.thisilva.alertachuva.risco.NivelRisco;
import br.com.thisilva.alertachuva.risco.ResultadoRisco;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

/**
 * "E se chovesse X?": aplica o mesmo cálculo a uma chuva hipotética, igual em toda a
 * cidade, sem gravar nada. Serve para entender o modelo e para demonstração fora do inverno.
 */
@RestController
@RequestMapping("/api")
@Transactional(readOnly = true)
public class SimulacaoController {

	public record SimulacaoBairroDto(BairroDto bairro, NivelDto nivel, NivelDto nivelAlagamento,
			NivelDto nivelDeslizamento, double indiceAlagamento, double indiceDeslizamento, List<String> motivos) {
	}

	private final BairroRepository bairros;

	private final CalculadoraRisco calculadora;

	public SimulacaoController(BairroRepository bairros, CalculadoraRisco calculadora) {
		this.bairros = bairros;
		this.calculadora = calculadora;
	}

	@GetMapping("/simulacao")
	public List<SimulacaoBairroDto> simular(
			@RequestParam(defaultValue = "0") @DecimalMin("0") @DecimalMax("300") double chuva3h,
			@RequestParam(defaultValue = "0") @DecimalMin("0") @DecimalMax("300") double previsao6h,
			@RequestParam(defaultValue = "0") @DecimalMin("0") @DecimalMax("600") double chuva72h,
			@RequestParam(defaultValue = "0") @DecimalMin("0") @DecimalMax("300") double previsao24h,
			@RequestParam(required = false) @DecimalMin("-2") @DecimalMax("3") Double mare) {

		// o simulador pede só 3 h e 3 dias; supomos que metade da chuva dos 3 dias caiu nas últimas 24 h
		double chuva24h = Math.min(chuva72h, Math.max(chuva3h, chuva72h / 2));
		Indicadores ind = new Indicadores(chuva3h, chuva24h, Math.max(chuva72h, chuva3h), previsao6h,
				Math.max(previsao24h, previsao6h), mare);

		return bairros.findAll().stream().map(b -> {
			ResultadoRisco r = calculadora.calcular(b, ind);
			return new SimulacaoBairroDto(BairroDto.de(b), NivelDto.de(r.nivel()), NivelDto.de(r.nivelAlagamento()),
					NivelDto.de(r.nivelDeslizamento()), r.indiceAlagamento(), r.indiceDeslizamento(), r.motivos());
		})
			.sorted(Comparator.comparing((SimulacaoBairroDto s) -> NivelRisco.valueOf(s.nivel().codigo())).reversed()
				.thenComparing(s -> -Math.max(s.indiceAlagamento() / 50, s.indiceDeslizamento() / 130)))
			.toList();
	}

}
