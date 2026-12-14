package br.com.thisilva.alertachuva.risco;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.thisilva.alertachuva.bairro.Bairro;
import br.com.thisilva.alertachuva.bairro.BairroRepository;
import br.com.thisilva.alertachuva.clima.ClimaProvider;
import br.com.thisilva.alertachuva.clima.SerieHoraria;

/**
 * Busca a previsão, calcula o risco de cada bairro, grava e avisa quem estiver ouvindo.
 * Guarda em memória as séries da última busca para os gráficos do frontend.
 */
@Service
public class MonitoramentoService {

	private static final Logger log = LoggerFactory.getLogger(MonitoramentoService.class);

	/** Publicado depois de cada rodada salva. */
	public record RodadaConcluida(OffsetDateTime calculadoEm) {
	}

	/** Estado da última tentativa, para o endpoint de status. */
	public record Status(OffsetDateTime ultimaAtualizacao, OffsetDateTime ultimaTentativa, String ultimoErro) {
	}

	private final BairroRepository bairros;

	private final AvaliacaoRepository avaliacoes;

	private final ClimaProvider clima;

	private final CalculadoraRisco calculadora;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	private final ReentrantLock trava = new ReentrantLock();

	private volatile Map<Long, SerieHoraria> chuvaAtual = Map.of();

	private volatile SerieHoraria mareAtual = SerieHoraria.vazia();

	private volatile Status status = new Status(null, null, null);

	public MonitoramentoService(BairroRepository bairros, AvaliacaoRepository avaliacoes, ClimaProvider clima,
			CalculadoraRisco calculadora, ApplicationEventPublisher eventos, Clock relogio) {
		this.bairros = bairros;
		this.avaliacoes = avaliacoes;
		this.clima = clima;
		this.calculadora = calculadora;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * Faz uma rodada completa. Se a fonte de dados falhar, mantém a última avaliação
	 * e registra o erro no status, sem derrubar nada.
	 *
	 * @return true se a rodada foi gravada
	 */
	@Transactional
	public boolean atualizar() {
		if (!trava.tryLock()) {
			return false; // já tem uma rodada em andamento
		}
		OffsetDateTime agora = OffsetDateTime.now(relogio).truncatedTo(ChronoUnit.SECONDS);
		try {
			List<Bairro> lista = bairros.findAll();
			Map<Long, SerieHoraria> chuva = clima.chuvaPorBairro(lista);
			SerieHoraria mare = buscarMareSemFalhar();

			LocalDateTime horaLocal = agora.toLocalDateTime().truncatedTo(ChronoUnit.HOURS);
			List<Avaliacao> novas = new ArrayList<>();
			for (Bairro b : lista) {
				SerieHoraria serie = chuva.getOrDefault(b.getId(), SerieHoraria.vazia());
				Indicadores ind = Indicadores.de(serie, mare, horaLocal);
				novas.add(new Avaliacao(b, agora, ind, calculadora.calcular(b, ind)));
			}
			avaliacoes.saveAll(novas);

			chuvaAtual = Map.copyOf(chuva);
			mareAtual = mare;
			status = new Status(agora, agora, null);
			log.info("Rodada de risco gravada: {} bairros", novas.size());
			eventos.publishEvent(new RodadaConcluida(agora));
			return true;
		}
		catch (RuntimeException e) {
			log.warn("Falha ao atualizar a previsão: {}", e.getMessage());
			status = new Status(status.ultimaAtualizacao(), agora, e.getMessage());
			return false;
		}
		finally {
			trava.unlock();
		}
	}

	private SerieHoraria buscarMareSemFalhar() {
		try {
			return clima.mare();
		}
		catch (RuntimeException e) {
			// sem maré o cálculo continua, só sem o agravante
			log.warn("Sem dado de maré: {}", e.getMessage());
			return SerieHoraria.vazia();
		}
	}

	public SerieHoraria chuvaDoBairro(Long bairroId) {
		return chuvaAtual.getOrDefault(bairroId, SerieHoraria.vazia());
	}

	public SerieHoraria mare() {
		return mareAtual;
	}

	public Status status() {
		return status;
	}

}
