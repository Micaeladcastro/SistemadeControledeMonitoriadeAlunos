package br.ucsal.monitoria.discente.repository;

import br.ucsal.monitoria.discente.model.Discente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DiscenteRepository extends JpaRepository<Discente, Long> {

    List<Discente> findAllByOrderByNomeAsc();

    Optional<Discente> findByLogin(String login);

    boolean existsByMatriculaIgnoreCase(String matricula);

    boolean existsByMatriculaIgnoreCaseAndIdNot(String matricula, Long id);
}
