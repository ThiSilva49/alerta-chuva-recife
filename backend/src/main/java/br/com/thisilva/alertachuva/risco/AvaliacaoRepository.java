package br.com.thisilva.alertachuva.risco;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Long> {

	/** A rodada mais recente: todos os bairros são avaliados com o mesmo horário. */
	@Query("""
			select a from Avaliacao a join fetch a.bairro
			where a.calculadoEm = (select max(b.calculadoEm) from Avaliacao b)
			""")
	List<Avaliacao> ultimaRodada();

	@Query("""
			select a from Avaliacao a join fetch a.bairro
			where a.bairro.id = :bairroId
			order by a.calculadoEm desc
			""")
	List<Avaliacao> historico(Long bairroId, Pageable limite);

}
