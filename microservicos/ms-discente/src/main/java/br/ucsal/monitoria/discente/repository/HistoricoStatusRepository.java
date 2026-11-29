package br.ucsal.monitoria.discente.repository;

import br.ucsal.monitoria.discente.model.HistoricoStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoricoStatusRepository extends JpaRepository<HistoricoStatus, Long> {

    List<HistoricoStatus> findByEntidadeIdOrderByDataHoraDesc(Long entidadeId);

    boolean existsByEntidadeId(Long entidadeId);
}
