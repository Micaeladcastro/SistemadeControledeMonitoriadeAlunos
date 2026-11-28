package br.ucsal.monitoria.discente.service;

import br.ucsal.monitoria.discente.dto.StatusDto;
import br.ucsal.monitoria.discente.model.HistoricoStatus;
import br.ucsal.monitoria.discente.model.Status;
import br.ucsal.monitoria.discente.repository.HistoricoStatusRepository;
import br.ucsal.monitoria.discente.security.UsuarioLogado;
import org.springframework.stereotype.Service;

import java.util.List;

/** Historico de ativacao/inativacao (com motivo) dos Discentes. */
@Service
public class HistoricoService {

    public static final String ENTIDADE = "DISCENTE";

    private final HistoricoStatusRepository repository;

    public HistoricoService(HistoricoStatusRepository repository) {
        this.repository = repository;
    }

    public void registrar(Long id, Status anterior, Status novo, String motivo) {
        HistoricoStatus h = new HistoricoStatus();
        h.setEntidadeId(id);
        h.setStatusAnterior(anterior);
        h.setStatusNovo(novo);
        h.setMotivo(motivo.trim());
        h.setUsuarioLogin(UsuarioLogado.loginAtualOuNull());
        repository.save(h);
    }

    public boolean possuiHistorico(Long id) {
        return repository.existsByEntidadeId(id);
    }

    public List<StatusDto.HistoricoResponse> listar(Long id) {
        return repository.findByEntidadeIdOrderByDataHoraDesc(id).stream()
                .map(h -> StatusDto.HistoricoResponse.from(ENTIDADE, h)).toList();
    }
}
