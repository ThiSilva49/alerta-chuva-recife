package br.com.thisilva.alertachuva.risco;

import java.time.Duration;
import java.time.Instant;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

import br.com.thisilva.alertachuva.config.AlertaProperties;

/** Roda a primeira atualização assim que a API sobe e depois a cada "alerta.intervalo". */
@Component
@ConditionalOnProperty(name = "alerta.agendamento-ativo", havingValue = "true", matchIfMissing = true)
public class Agendador {

	private final MonitoramentoService monitoramento;

	private final TaskScheduler scheduler;

	private final Duration intervalo;

	public Agendador(MonitoramentoService monitoramento, TaskScheduler scheduler, AlertaProperties props) {
		this.monitoramento = monitoramento;
		this.scheduler = scheduler;
		this.intervalo = props.intervalo();
	}

	@EventListener(ApplicationReadyEvent.class)
	public void iniciar() {
		scheduler.scheduleWithFixedDelay(monitoramento::atualizar, Instant.now(), intervalo);
	}

}
