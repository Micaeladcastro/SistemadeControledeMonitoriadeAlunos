package br.ucsal.monitoria.ies.repository;

import br.ucsal.monitoria.ies.model.Ies;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IesRepository extends JpaRepository<Ies, Long> {

    List<Ies> findAllByOrderByNomeAsc();

    boolean existsBySiglaIgnoreCase(String sigla);

    boolean existsBySiglaIgnoreCaseAndIdNot(String sigla, Long id);
}
