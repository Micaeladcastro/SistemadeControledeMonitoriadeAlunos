package br.ucsal.monitoria.docente.service;

import br.ucsal.monitoria.docente.client.CentroAcademicoClient;
import br.ucsal.monitoria.docente.dto.CentroAcademicoResumoDto;
import br.ucsal.monitoria.docente.dto.DocenteDto;
import br.ucsal.monitoria.docente.dto.StatusDto;
import br.ucsal.monitoria.docente.exception.NaoEncontradoException;
import br.ucsal.monitoria.docente.exception.RegraNegocioException;
import br.ucsal.monitoria.docente.model.Docente;
import br.ucsal.monitoria.docente.model.Status;
import br.ucsal.monitoria.docente.repository.DocenteRepository;
import br.ucsal.monitoria.docente.security.UsuarioLogado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** Regras de negocio de Docente (as mesmas do monolito). */
@Service
public class DocenteService {

    private final DocenteRepository repository;
    private final HistoricoService historicoService;
    private final CentroAcademicoClient centroAcademicoClient;

    public DocenteService(DocenteRepository repository, HistoricoService historicoService,
                          CentroAcademicoClient centroAcademicoClient) {
        this.repository = repository;
        this.historicoService = historicoService;
        this.centroAcademicoClient = centroAcademicoClient;
    }

    /** Lista em ordem de nome. Filtros opcionais: status (relatorio 5.2) e CA (regra de exclusao do CA). */
    @Transactional(readOnly = true)
    public List<DocenteDto.Response> listar(Status status, Long centroAcademicoId) {
        var lista = repository.findAllByOrderByNomeAsc().stream()
                .filter(d -> status == null || d.getStatus() == status)
                .filter(d -> centroAcademicoId == null || d.getCentroAcademicoId().equals(centroAcademicoId))
                .toList();
        if (lista.isEmpty()) {
            return List.of();
        }
        Map<Long, CentroAcademicoResumoDto> cas = centroAcademicoClient.todosPorId(); // uma unica chamada
        return lista.stream().map(d -> DocenteDto.Response.from(d, sigla(cas.get(d.getCentroAcademicoId())))).toList();
    }

    @Transactional(readOnly = true)
    public DocenteDto.Response buscar(Long id) {
        Docente d = buscarEntidade(id);
        return DocenteDto.Response.from(d, sigla(centroAcademicoClient.todosPorId().get(d.getCentroAcademicoId())));
    }

    /** Cadastro de docente do usuario logado (pelo login do token). 404 se o usuario nao for docente. */
    @Transactional(readOnly = true)
    public DocenteDto.Response meu() {
        Docente d = repository.findByLogin(UsuarioLogado.login())
                .orElseThrow(() -> new NaoEncontradoException("Docente do usuario", UsuarioLogado.login()));
        return DocenteDto.Response.from(d, null);
    }

    @Transactional(readOnly = true)
    public List<StatusDto.HistoricoResponse> historico(Long id) {
        buscarEntidade(id);
        return historicoService.listar(id);
    }

    @Transactional
    public DocenteDto.Response criar(DocenteDto.Request req) {
        String matricula = req.matricula().trim();
        if (repository.existsByMatriculaIgnoreCase(matricula)) {
            throw new RegraNegocioException("Ja existe um docente com a matricula " + matricula);
        }
        CentroAcademicoResumoDto ca = caAtivo(req.centroAcademicoId());
        Docente d = new Docente();
        d.setLogin(matricula); // login = matricula (o orquestrador cria o login no ms-autenticacao)
        preencher(d, req, ca);
        return DocenteDto.Response.from(repository.save(d), ca.sigla());
    }

    @Transactional
    public DocenteDto.Response atualizar(Long id, DocenteDto.Request req) {
        Docente d = buscarEntidade(id);
        if (repository.existsByMatriculaIgnoreCaseAndIdNot(req.matricula().trim(), id)) {
            throw new RegraNegocioException("Ja existe um docente com a matricula " + req.matricula());
        }
        // Mantendo o mesmo CA, ele so precisa existir; trocando de CA, o novo precisa estar ativo
        CentroAcademicoResumoDto ca = d.getCentroAcademicoId().equals(req.centroAcademicoId())
                ? centroAcademicoClient.buscar(req.centroAcademicoId()) : caAtivo(req.centroAcademicoId());
        preencher(d, req, ca);
        return DocenteDto.Response.from(repository.saveAndFlush(d), ca.sigla());
    }

    /**
     * Docente nao e excluido, so inativado (com motivo e historico).
     * O orquestrador do Gateway sincroniza o login no ms-autenticacao (docente inativo perde o acesso).
     */
    @Transactional
    public DocenteDto.Response alterarStatus(Long id, Status novo, String motivo) {
        Docente d = buscarEntidade(id);
        if (d.getStatus() == novo) {
            throw new RegraNegocioException("O docente ja esta " + novo);
        }
        historicoService.registrar(id, d.getStatus(), novo, motivo);
        d.setStatus(novo);
        return DocenteDto.Response.from(d, null);
    }

    private Docente buscarEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> new NaoEncontradoException("Docente", id));
    }

    /** Cadastros inativos nao recebem vinculos novos. */
    private CentroAcademicoResumoDto caAtivo(Long id) {
        CentroAcademicoResumoDto ca = centroAcademicoClient.buscar(id);
        if (ca.status() != Status.ATIVO) {
            throw new RegraNegocioException("O Centro Academico " + ca.sigla() + " esta inativo");
        }
        return ca;
    }

    private void preencher(Docente d, DocenteDto.Request req, CentroAcademicoResumoDto ca) {
        d.setMatricula(req.matricula().trim());
        d.setNome(req.nome().trim());
        d.setEmail(req.email().trim());
        d.setTelefone(req.telefone().trim());
        d.setCentroAcademicoId(ca.id());
        d.setCentroAcademicoSigla(ca.sigla());
    }

    private static String sigla(CentroAcademicoResumoDto ca) {
        return ca == null ? null : ca.sigla();
    }
}
