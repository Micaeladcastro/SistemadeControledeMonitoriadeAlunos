package br.ucsal.monitoria.centroacademico.service;

import br.ucsal.monitoria.centroacademico.client.IesClient;
import br.ucsal.monitoria.centroacademico.client.VinculosClient;
import br.ucsal.monitoria.centroacademico.dto.CentroAcademicoDto;
import br.ucsal.monitoria.centroacademico.dto.IesResumoDto;
import br.ucsal.monitoria.centroacademico.dto.StatusDto;
import br.ucsal.monitoria.centroacademico.exception.NaoEncontradoException;
import br.ucsal.monitoria.centroacademico.exception.RegraNegocioException;
import br.ucsal.monitoria.centroacademico.model.CentroAcademico;
import br.ucsal.monitoria.centroacademico.model.Status;
import br.ucsal.monitoria.centroacademico.repository.CentroAcademicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** Regras de negocio de Centro Academico (as mesmas do monolito). */
@Service
public class CentroAcademicoService {

    private final CentroAcademicoRepository repository;
    private final HistoricoService historicoService;
    private final IesClient iesClient;
    private final VinculosClient vinculosClient;

    public CentroAcademicoService(CentroAcademicoRepository repository, HistoricoService historicoService,
                                  IesClient iesClient, VinculosClient vinculosClient) {
        this.repository = repository;
        this.historicoService = historicoService;
        this.iesClient = iesClient;
        this.vinculosClient = vinculosClient;
    }

    /** Lista os CAs em ordem de nome. Filtros opcionais: IES e status. */
    @Transactional(readOnly = true)
    public List<CentroAcademicoDto.Response> listar(Long iesId, Status status) {
        var lista = iesId == null ? repository.findAllByOrderByNomeAsc() : repository.findByIesIdOrderByNomeAsc(iesId);
        if (lista.isEmpty()) {
            return List.of();
        }
        Map<Long, String> siglas = iesClient.siglasPorId(); // uma unica chamada ao ms-ies para a lista toda
        return lista.stream()
                .filter(c -> status == null || c.getStatus() == status)
                .map(c -> CentroAcademicoDto.Response.from(c, siglas.get(c.getIesId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CentroAcademicoDto.Response buscar(Long id) {
        CentroAcademico ca = buscarEntidade(id);
        return CentroAcademicoDto.Response.from(ca, iesClient.siglasPorId().get(ca.getIesId()));
    }

    @Transactional(readOnly = true)
    public List<StatusDto.HistoricoResponse> historico(Long id) {
        buscarEntidade(id);
        return historicoService.listar(id);
    }

    @Transactional
    public CentroAcademicoDto.Response criar(CentroAcademicoDto.Request req) {
        IesResumoDto ies = iesAtiva(req.iesId());
        if (repository.existsByIesIdAndSiglaIgnoreCase(ies.id(), req.sigla().trim())) {
            throw new RegraNegocioException("Ja existe um CA com a sigla " + req.sigla() + " nesta IES");
        }
        CentroAcademico ca = new CentroAcademico();
        preencher(ca, req, ies);
        return CentroAcademicoDto.Response.from(repository.save(ca), ies.sigla());
    }

    @Transactional
    public CentroAcademicoDto.Response atualizar(Long id, CentroAcademicoDto.Request req) {
        CentroAcademico ca = buscarEntidade(id);
        // Mantendo a mesma IES, ela so precisa existir; trocando de IES, a nova precisa estar ativa
        IesResumoDto ies = ca.getIesId().equals(req.iesId()) ? iesClient.buscar(req.iesId()) : iesAtiva(req.iesId());
        if (repository.existsByIesIdAndSiglaIgnoreCaseAndIdNot(ies.id(), req.sigla().trim(), id)) {
            throw new RegraNegocioException("Ja existe um CA com a sigla " + req.sigla() + " nesta IES");
        }
        preencher(ca, req, ies);
        return CentroAcademicoDto.Response.from(repository.saveAndFlush(ca), ies.sigla());
    }

    @Transactional
    public CentroAcademicoDto.Response alterarStatus(Long id, Status novo, String motivo) {
        CentroAcademico ca = buscarEntidade(id);
        if (ca.getStatus() == novo) {
            throw new RegraNegocioException("O Centro Academico ja esta " + novo);
        }
        String sigla = null;
        if (novo == Status.ATIVO) {
            IesResumoDto ies = iesClient.buscar(ca.getIesId());
            if (ies.status() != Status.ATIVO) {
                throw new RegraNegocioException("Nao e possivel ativar um CA de uma IES inativa");
            }
            sigla = ies.sigla();
        }
        historicoService.registrar(id, ca.getStatus(), novo, motivo);
        ca.setStatus(novo);
        return CentroAcademicoDto.Response.from(ca, sigla);
    }

    /**
     * So exclui se nao houver historico vinculado: alteracoes de status (neste servico),
     * cursos (ms-curso) ou docentes (ms-docente). Caso contrario, o CA deve ser inativado.
     */
    @Transactional
    public void excluir(Long id) {
        CentroAcademico ca = buscarEntidade(id);
        if (historicoService.possuiHistorico(id) || vinculosClient.existeCurso(id) || vinculosClient.existeDocente(id)) {
            throw new RegraNegocioException("O Centro Academico possui historico vinculado e nao pode ser excluido. Inative-o.");
        }
        repository.delete(ca);
    }

    private CentroAcademico buscarEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> new NaoEncontradoException("Centro Academico", id));
    }

    /** Cadastros inativos nao recebem vinculos novos. */
    private IesResumoDto iesAtiva(Long iesId) {
        IesResumoDto ies = iesClient.buscar(iesId);
        if (ies.status() != Status.ATIVO) {
            throw new RegraNegocioException("A IES " + ies.sigla() + " esta inativa");
        }
        return ies;
    }

    private void preencher(CentroAcademico ca, CentroAcademicoDto.Request req, IesResumoDto ies) {
        ca.setSigla(req.sigla().trim());
        ca.setNome(req.nome().trim());
        ca.setEmail(req.email().trim());
        ca.setTelefone(req.telefone().trim());
        ca.setCoordenador(req.coordenador().trim());
        ca.setIesId(ies.id());
        ca.setIesSigla(ies.sigla());
    }
}
