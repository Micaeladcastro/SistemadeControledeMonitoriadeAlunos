package br.ucsal.monitoria.centroacademico.repository;

import br.ucsal.monitoria.centroacademico.model.HistoricoStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoricoStatusRepository extends JpaRepository<HistoricoStatus, Long> {

    List<HistoricoStatus> findByEntidadeIdOrderByDataHoraDesc(Long entidadeId);

    boolean existsByEntidadeId(Long entidadeId);
}
