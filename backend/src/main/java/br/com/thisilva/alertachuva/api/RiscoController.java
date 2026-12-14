package br.com.thisilva.alertachuva.api;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.thisilva.alertachuva.api.Dtos.BairroDto;
import br.com.thisilva.alertachuva.api.Dtos.DetalheDto;
import br.com.thisilva.alertachuva.api.Dtos.HistoricoDto;
import br.com.thisilva.alertachuva.api.Dtos.PainelDto;
import br.com.thisilva.alertachuva.api.Dtos.PontoSerieDto;
import br.com.thisilva.alertachuva.api.Dtos.RiscoBairroDto;
import br.com.thisilva.alertachuva.bairro.Bairro;
import br.com.thisilva.alertachuva.bairro.BairroRepository;
import br.com.thisilva.alertachuva.clima.SerieHoraria;
import br.com.thisilva.alertachuva.risco.Avaliacao;
import br.com.thisilva.alertachuva.risco.AvaliacaoRepository;
import br.com.thisilva.alertachuva.risco.MonitoramentoService;
import br.com.thisilva.alertachuva.risco.NivelRisco;

@RestController
@RequestMapping("/api")
@Transactional(readOnly = true)
public class RiscoController {

	/** Mais grave primeiro; empate decidido pelo maior índice. */
	private static final Comparator<Avaliacao> MAIS_GRAVE_PRIMEIRO = Comparator
		.comparing(Avaliacao::getNivel).reversed()
		.thenComparing(a -> -Math.max(a.getIndiceAlagamento() / 50, a.getIndiceDeslizamento() / 130))
		.thenComparing(a -> a.getBairro().getNome());

	private final BairroRepository bairros;

	private final AvaliacaoRepository avaliacoes;

	private final MonitoramentoService monitoramento;

	private final Clock relogio;

	public RiscoController(BairroRepository bairros, AvaliacaoRepository avaliacoes,
			MonitoramentoService monitoramento, Clock relogio) {
		this.bairros = bairros;
		this.avaliacoes = avaliacoes;
		this.monitoramento = monitoramento;
		this.relogio = relogio;
	}

	@GetMapping("/bairros")
	public List<BairroDto> bairros() {
		return bairros.findAllByOrderByNomeAsc().stream().map(BairroDto::de).toList();
	}

	@GetMapping("/risco")
	public PainelDto painel() {
		List<Avaliacao> rodada = new ArrayList<>(avaliacoes.ultimaRodada());
		rodada.sort(MAIS_GRAVE_PRIMEIRO);

		Map<String, Long> total = new LinkedHashMap<>();
		for (NivelRisco n : NivelRisco.values()) {
			total.put(n.name(), rodada.stream().filter(a -> a.getNivel() == n).count());
		}
		return new PainelDto(rodada.isEmpty() ? null : rodada.getFirst().getCalculadoEm(), total,
				rodada.stream().map(RiscoBairroDto::de).toList());
	}

	@GetMapping("/risco/{slug}")
	public DetalheDto detalhe(@PathVariable String slug) {
		Bairro bairro = bairros.findBySlug(slug)
			.orElseThrow(() -> new NaoEncontradoException("Bairro não encontrado: " + slug));

		List<Avaliacao> hist = avaliacoes.historico(bairro.getId(), PageRequest.of(0, 96));
		if (hist.isEmpty()) {
			throw new NaoEncontradoException("Ainda não há avaliação para " + bairro.getNome());
		}
		List<HistoricoDto> historico = hist.reversed().stream()
			.map(a -> new HistoricoDto(a.getCalculadoEm(), a.getNivel().name(), a.getIndiceAlagamento(),
					a.getIndiceDeslizamento()))
			.toList();

		return new DetalheDto(RiscoBairroDto.de(hist.getFirst()), serie(bairro), historico);
	}

	@GetMapping("/status")
	public MonitoramentoService.Status status() {
		return monitoramento.status();
	}

	/** Das 24 h passadas às 24 h seguintes: chuva do bairro e maré na mesma linha do tempo. */
	private List<PontoSerieDto> serie(Bairro bairro) {
		LocalDateTime agora = LocalDateTime.now(relogio).truncatedTo(ChronoUnit.HOURS);
		SerieHoraria chuva = monitoramento.chuvaDoBairro(bairro.getId());
		SerieHoraria mare = monitoramento.mare();

		Map<LocalDateTime, Double> marePorHora = new LinkedHashMap<>();
		for (int i = 0; i < mare.horas().size(); i++) {
			marePorHora.put(mare.horas().get(i), mare.valores().get(i));
		}
		List<PontoSerieDto> pontos = new ArrayList<>();
		for (int i = 0; i < chuva.horas().size(); i++) {
			LocalDateTime h = chuva.horas().get(i);
			if (h.isAfter(agora.minusHours(24)) && !h.isAfter(agora.plusHours(24))) {
				pontos.add(new PontoSerieDto(h, chuva.valores().get(i), marePorHora.get(h), h.isAfter(agora)));
			}
		}
		return pontos;
	}

}
