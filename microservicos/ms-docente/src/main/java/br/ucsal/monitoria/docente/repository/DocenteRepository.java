package br.ucsal.monitoria.docente.repository;

import br.ucsal.monitoria.docente.model.Docente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocenteRepository extends JpaRepository<Docente, Long> {

    List<Docente> findAllByOrderByNomeAsc();

    Optional<Docente> findByLogin(String login);

    boolean existsByMatriculaIgnoreCase(String matricula);

    boolean existsByMatriculaIgnoreCaseAndIdNot(String matricula, Long id);
}
