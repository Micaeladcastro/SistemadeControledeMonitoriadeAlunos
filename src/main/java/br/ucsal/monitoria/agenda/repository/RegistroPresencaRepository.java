package br.ucsal.monitoria.agenda.repository;

import br.ucsal.monitoria.agenda.entity.RegistroPresenca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RegistroPresencaRepository extends JpaRepository<RegistroPresenca, Long> {

    List<RegistroPresenca> findByDisciplinaId(Long disciplinaId);

    List<RegistroPresenca> findByDisciplinaIdIn(Collection<Long> disciplinaIds);

    Optional<RegistroPresenca> findByDisciplinaIdAndDataAndHoraInicio(Long disciplinaId, LocalDate data, LocalTime horaInicio);

    Optional<RegistroPresenca> findByIdAndDisciplinaUsuarioId(Long id, Long usuarioId);
}
