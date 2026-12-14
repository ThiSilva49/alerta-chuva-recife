package br.com.thisilva.alertachuva.bairro;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BairroRepository extends JpaRepository<Bairro, Long> {

	Optional<Bairro> findBySlug(String slug);

	List<Bairro> findAllByOrderByNomeAsc();

}
