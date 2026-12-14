package br.com.thisilva.alertachuva.api;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import br.com.thisilva.alertachuva.bairro.Bairro;
import br.com.thisilva.alertachuva.risco.Avaliacao;
import br.com.thisilva.alertachuva.risco.NivelRisco;

/** Objetos que a API devolve. Ficam separados das entidades para o JSON não depender do banco. */
public final class Dtos {

	private Dtos() {
	}

	public record BairroDto(String slug, String nome, int rpa, String terreno, double latitude, double longitude,
			double suscAlagamento, double suscDeslizamento) {

		static BairroDto de(Bairro b) {
			return new BairroDto(b.getSlug(), b.getNome(), b.getRpa(), b.getTerreno().name(), b.getLatitude(),
					b.getLongitude(), b.getSuscAlagamento(), b.getSuscDeslizamento());
		}
	}

	public record NivelDto(String codigo, String rotulo) {

		static NivelDto de(NivelRisco n) {
			return new NivelDto(n.name(), n.rotulo());
		}
	}

	public record RiscoBairroDto(BairroDto bairro, NivelDto nivel, NivelDto nivelAlagamento,
			NivelDto nivelDeslizamento, double indiceAlagamento, double indiceDeslizamento, double chuva3h,
			double chuva24h, double chuva72h, double previsao6h, double previsao24h, Double mareMax6h,
			List<String> motivos, OffsetDateTime calculadoEm) {

		static RiscoBairroDto de(Avaliacao a) {
			List<String> motivos = a.getMotivos() == null || a.getMotivos().isBlank() ? List.of()
					: Arrays.asList(a.getMotivos().split("\n"));
			return new RiscoBairroDto(BairroDto.de(a.getBairro()), NivelDto.de(a.getNivel()),
					NivelDto.de(a.getNivelAlagamento()), NivelDto.de(a.getNivelDeslizamento()),
					a.getIndiceAlagamento(), a.getIndiceDeslizamento(), a.getChuva3h(), a.getChuva24h(),
					a.getChuva72h(), a.getPrevisao6h(), a.getPrevisao24h(), a.getMareMax6h(), motivos,
					a.getCalculadoEm());
		}
	}

	public record PainelDto(OffsetDateTime calculadoEm, Map<String, Long> totalPorNivel,
			List<RiscoBairroDto> bairros) {
	}

	public record PontoSerieDto(LocalDateTime hora, double chuva, Double mare, boolean previsao) {
	}

	public record HistoricoDto(OffsetDateTime calculadoEm, String nivel, double indiceAlagamento,
			double indiceDeslizamento) {
	}

	public record DetalheDto(RiscoBairroDto atual, List<PontoSerieDto> serie, List<HistoricoDto> historico) {
	}

}
