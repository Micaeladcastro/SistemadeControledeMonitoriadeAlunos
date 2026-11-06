package br.ucsal.monitoria.agenda.repository;

import br.ucsal.monitoria.agenda.entity.AlteracaoCronograma;
import br.ucsal.monitoria.agenda.entity.TipoAlteracao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AlteracaoCronogramaRepository extends JpaRepository<AlteracaoCronograma, Long> {

    List<AlteracaoCronograma> findByDisciplinaIdOrderByDataAscHoraInicioAsc(Long disciplinaId);

    List<AlteracaoCronograma> findByDisciplinaIdIn(Collection<Long> disciplinaIds);

    Optional<AlteracaoCronograma> findByIdAndDisciplinaUsuarioId(Long id, Long usuarioId);

    boolean existsByDisciplinaIdAndTipoAndDataAndHoraInicio(Long disciplinaId, TipoAlteracao tipo, LocalDate data,
                                                            LocalTime horaInicio);
}
