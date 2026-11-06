package br.ucsal.monitoria.agenda.repository;

import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Todas as consultas filtram pelo usuario dono (RNF04). */
public interface DisciplinaEstudanteRepository extends JpaRepository<DisciplinaEstudante, Long> {

    @EntityGraph(attributePaths = "horarios")
    List<DisciplinaEstudante> findByUsuarioIdOrderByNomeAsc(Long usuarioId);

    @EntityGraph(attributePaths = "horarios")
    Optional<DisciplinaEstudante> findByIdAndUsuarioId(Long id, Long usuarioId);
}
