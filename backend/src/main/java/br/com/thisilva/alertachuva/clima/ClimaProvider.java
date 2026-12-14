package br.com.thisilva.alertachuva.clima;

import java.util.List;
import java.util.Map;

import br.com.thisilva.alertachuva.bairro.Bairro;

/** De onde vêm os dados de chuva e maré. Interface para poder trocar a fonte nos testes. */
public interface ClimaProvider {

	/** Chuva hora a hora (últimos 3 dias + próximos 2) para cada bairro, por id. */
	Map<Long, SerieHoraria> chuvaPorBairro(List<Bairro> bairros);

	/** Altura do mar em relação ao nível médio (m), hora a hora. Maré alta segura a água dos canais. */
	SerieHoraria mare();

}
