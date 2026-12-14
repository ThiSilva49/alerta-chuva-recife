package br.com.thisilva.alertachuva.api;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import br.com.thisilva.alertachuva.risco.MonitoramentoService.RodadaConcluida;

/**
 * Server-Sent Events: o painel fica conectado aqui e recarrega sozinho quando sai uma
 * rodada nova, sem precisar ficar perguntando de tempos em tempos.
 */
@RestController
@RequestMapping("/api")
public class EventosController {

	private final List<SseEmitter> conectados = new CopyOnWriteArrayList<>();

	@GetMapping("/eventos")
	public SseEmitter conectar() {
		SseEmitter emitter = new SseEmitter(0L); // sem timeout: o navegador reconecta se cair
		conectados.add(emitter);
		emitter.onCompletion(() -> conectados.remove(emitter));
		emitter.onTimeout(() -> conectados.remove(emitter));
		emitter.onError(e -> conectados.remove(emitter));
		try {
			// primeiro evento já na conexão: o navegador fica sabendo na hora que está ligado
			emitter.send(SseEmitter.event().name("conectado").data("ok"));
		}
		catch (IOException e) {
			conectados.remove(emitter);
		}
		return emitter;
	}

	/** Só avisa depois do commit, para o painel não ler o banco antes da rodada estar gravada. */
	@TransactionalEventListener
	public void aoConcluirRodada(RodadaConcluida rodada) {
		for (SseEmitter emitter : conectados) {
			try {
				emitter.send(SseEmitter.event().name("rodada").data(rodada.calculadoEm().toString()));
			}
			catch (IOException | IllegalStateException e) {
				conectados.remove(emitter);
			}
		}
	}

	int totalConectados() {
		return conectados.size();
	}

}
