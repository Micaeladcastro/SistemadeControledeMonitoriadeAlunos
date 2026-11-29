package br.ucsal.monitoria.ies.service;

import br.ucsal.monitoria.ies.client.CentroAcademicoClient;
import br.ucsal.monitoria.ies.dto.IesDto;
import br.ucsal.monitoria.ies.dto.StatusDto;
import br.ucsal.monitoria.ies.exception.NaoEncontradoException;
import br.ucsal.monitoria.ies.exception.RegraNegocioException;
import br.ucsal.monitoria.ies.model.Ies;
import br.ucsal.monitoria.ies.model.ProReitoria;
import br.ucsal.monitoria.ies.model.Status;
import br.ucsal.monitoria.ies.repository.IesRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IesService {

    private final IesRepository repository;
    private final HistoricoService historicoService;
    private final CentroAcademicoClient centroAcademicoClient;

    public IesService(IesRepository repository, HistoricoService historicoService,
                      CentroAcademicoClient centroAcademicoClient) {
        this.repository = repository;
        this.historicoService = historicoService;
        this.centroAcademicoClient = centroAcademicoClient;
    }

    @Transactional(readOnly = true)
    public List<IesDto.Response> listar(Status status) {
        return repository.findAllByOrderByNomeAsc().stream()
                .filter(i -> status == null || i.getStatus() == status)
                .map(IesDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public IesDto.Response buscar(Long id) {
        return IesDto.Response.from(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public List<StatusDto.HistoricoResponse> historico(Long id) {
        buscarEntidade(id);
        return historicoService.listar(id);
    }

    @Transactional
    public IesDto.Response criar(IesDto.Request req) {
        if (repository.existsBySiglaIgnoreCase(req.sigla().trim())) {
            throw new RegraNegocioException("Ja existe uma IES com a sigla " + req.sigla());
        }
        Ies ies = new Ies();
        preencher(ies, req);
        return IesDto.Response.from(repository.save(ies));
    }

    @Transactional
    public IesDto.Response atualizar(Long id, IesDto.Request req) {
        Ies ies = buscarEntidade(id);
        if (repository.existsBySiglaIgnoreCaseAndIdNot(req.sigla().trim(), id)) {
            throw new RegraNegocioException("Ja existe uma IES com a sigla " + req.sigla());
        }
        preencher(ies, req);
        return IesDto.Response.from(repository.saveAndFlush(ies));
    }

    @Transactional
    public IesDto.Response alterarStatus(Long id, Status novo, String motivo) {
        Ies ies = buscarEntidade(id);
        if (ies.getStatus() == novo) {
            throw new RegraNegocioException("A IES ja esta " + novo);
        }
        historicoService.registrar(id, ies.getStatus(), novo, motivo);
        ies.setStatus(novo);
        return IesDto.Response.from(ies);
    }

    @Transactional
    public void excluir(Long id) {
        Ies ies = buscarEntidade(id);
        if (historicoService.possuiHistorico(id) || centroAcademicoClient.existeCentroAcademicoNaIes(id)) {
            throw new RegraNegocioException("A IES possui historico vinculado e nao pode ser excluida. Inative-a.");
        }
        repository.delete(ies);
    }

    private Ies buscarEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> new NaoEncontradoException("IES", id));
    }

    private void preencher(Ies ies, IesDto.Request req) {
        ies.setSigla(req.sigla().trim());
        ies.setNome(req.nome().trim());
        ies.setEmail(req.email().trim());
        ies.setTelefone(req.telefone().trim());
        ies.setReitor(req.reitor().trim());
        ies.getProReitorias().clear();
        if (req.proReitorias() != null) {
            req.proReitorias().forEach(p -> {
                ProReitoria pr = new ProReitoria();
                pr.setIes(ies);
                pr.setNome(p.nome().trim());
                pr.setNomeado(p.nomeado().trim());
                pr.setDataNomeacao(p.dataNomeacao());
                ies.getProReitorias().add(pr);
            });
        }
    }
}
