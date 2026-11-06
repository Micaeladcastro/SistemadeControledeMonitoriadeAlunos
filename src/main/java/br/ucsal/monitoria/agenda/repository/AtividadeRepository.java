package br.ucsal.monitoria.agenda.repository;

import br.ucsal.monitoria.agenda.entity.Atividade;
import br.ucsal.monitoria.agenda.entity.StatusAtividade;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

    @EntityGraph(attributePaths = "disciplina")
    Optional<Atividade> findByIdAndDisciplinaUsuarioId(Long id, Long usuarioId);

    /** Filtros opcionais (null = todos). */
    @EntityGraph(attributePaths = "disciplina")
    @Query("""
            select a from Atividade a
            where a.disciplina.usuario.id = :usuarioId
              and (:disciplinaId is null or a.disciplina.id = :disciplinaId)
              and (:status is null or a.status = :status)
              and (cast(:inicio as date) is null or a.dataEntrega >= :inicio)
              and (cast(:fim as date) is null or a.dataEntrega <= :fim)
            order by a.dataEntrega asc, a.id asc""")
    List<Atividade> buscar(Long usuarioId, Long disciplinaId, StatusAtividade status, LocalDate inicio, LocalDate fim);

    List<Atividade> findByDisciplinaIdOrderByDataEntregaAsc(Long disciplinaId);
}
