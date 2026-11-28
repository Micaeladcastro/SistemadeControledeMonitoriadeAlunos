package br.ucsal.monitoria.centroacademico.service;

import br.ucsal.monitoria.centroacademico.dto.StatusDto;
import br.ucsal.monitoria.centroacademico.model.HistoricoStatus;
import br.ucsal.monitoria.centroacademico.model.Status;
import br.ucsal.monitoria.centroacademico.repository.HistoricoStatusRepository;
import br.ucsal.monitoria.centroacademico.security.UsuarioLogado;
import org.springframework.stereotype.Service;

import java.util.List;

/** Historico de ativacao/inativacao (com motivo) dos Centros Academicos. */
@Service
public class HistoricoService {

    public static final String ENTIDADE = "CENTRO_ACADEMICO";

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
