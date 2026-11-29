package br.ucsal.monitoria.docente.service;

import br.ucsal.monitoria.docente.dto.StatusDto;
import br.ucsal.monitoria.docente.model.HistoricoStatus;
import br.ucsal.monitoria.docente.model.Status;
import br.ucsal.monitoria.docente.repository.HistoricoStatusRepository;
import br.ucsal.monitoria.docente.security.UsuarioLogado;
import org.springframework.stereotype.Service;

import java.util.List;

/** Historico de ativacao/inativacao (com motivo) dos Docentes. */
@Service
public class HistoricoService {

    public static final String ENTIDADE = "DOCENTE";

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
