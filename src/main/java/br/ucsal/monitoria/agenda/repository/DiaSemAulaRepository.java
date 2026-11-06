package br.ucsal.monitoria.agenda.repository;

import br.ucsal.monitoria.agenda.entity.DiaSemAula;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DiaSemAulaRepository extends JpaRepository<DiaSemAula, Long> {

    List<DiaSemAula> findByUsuarioIdOrderByDataInicioAsc(Long usuarioId);

    Optional<DiaSemAula> findByIdAndUsuarioId(Long id, Long usuarioId);

    /** Dias sem aula que se sobrepoem ao intervalo [inicio, fim]. */
    @Query("""
            select d from DiaSemAula d
            where d.usuario.id = :usuarioId and d.dataInicio <= :fim and d.dataFim >= :inicio
            order by d.dataInicio""")
    List<DiaSemAula> buscarNoIntervalo(Long usuarioId, LocalDate inicio, LocalDate fim);
}
