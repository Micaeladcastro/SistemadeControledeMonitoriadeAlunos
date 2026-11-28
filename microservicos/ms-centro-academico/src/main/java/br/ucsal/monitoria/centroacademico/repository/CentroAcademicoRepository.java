package br.ucsal.monitoria.centroacademico.repository;

import br.ucsal.monitoria.centroacademico.model.CentroAcademico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CentroAcademicoRepository extends JpaRepository<CentroAcademico, Long> {

    List<CentroAcademico> findAllByOrderByNomeAsc();

    List<CentroAcademico> findByIesIdOrderByNomeAsc(Long iesId);

    boolean existsByIesIdAndSiglaIgnoreCase(Long iesId, String sigla);

    boolean existsByIesIdAndSiglaIgnoreCaseAndIdNot(Long iesId, String sigla, Long id);
}
