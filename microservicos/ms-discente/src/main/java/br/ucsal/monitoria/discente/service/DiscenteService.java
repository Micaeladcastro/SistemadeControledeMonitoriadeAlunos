package br.ucsal.monitoria.discente.service;

import br.ucsal.monitoria.discente.client.CursoClient;
import br.ucsal.monitoria.discente.dto.CursoResumoDto;
import br.ucsal.monitoria.discente.dto.DiscenteDto;
import br.ucsal.monitoria.discente.dto.StatusDto;
import br.ucsal.monitoria.discente.exception.NaoEncontradoException;
import br.ucsal.monitoria.discente.exception.RegraNegocioException;
import br.ucsal.monitoria.discente.model.Discente;
import br.ucsal.monitoria.discente.model.Status;
import br.ucsal.monitoria.discente.repository.DiscenteRepository;
import br.ucsal.monitoria.discente.security.UsuarioLogado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** Regras de negocio de Discente (as mesmas do monolito). */
@Service
public class DiscenteService {

    private final DiscenteRepository repository;
    private final HistoricoService historicoService;
    private final CursoClient cursoClient;

    public DiscenteService(DiscenteRepository repository, HistoricoService historicoService, CursoClient cursoClient) {
        this.repository = repository;
        this.historicoService = historicoService;
        this.cursoClient = cursoClient;
    }

    /** Lista em ordem de nome. Filtros opcionais: curso (usado pelo ms-curso na regra de exclusao) e status. */
    @Transactional(readOnly = true)
    public List<DiscenteDto.Response> listar(Long cursoId, Status status) {
        var lista = repository.findAllByOrderByNomeAsc().stream()
                .filter(d -> cursoId == null || d.getCursoId().equals(cursoId))
                .filter(d -> status == null || d.getStatus() == status)
                .toList();
        if (lista.isEmpty()) {
            return List.of();
        }
        Map<Long, CursoResumoDto> cursos = cursoClient.todosPorId(); // uma unica chamada ao ms-curso
        return lista.stream().map(d -> DiscenteDto.Response.from(d, cursos.get(d.getCursoId()))).toList();
    }

    @Transactional(readOnly = true)
    public DiscenteDto.Response buscar(Long id) {
        Discente d = buscarEntidade(id);
        return DiscenteDto.Response.from(d, cursoClient.todosPorId().get(d.getCursoId()));
    }

    /** Cadastro de discente do usuario logado (pelo login do token). 404 se o usuario nao for discente. */
    @Transactional(readOnly = true)
    public DiscenteDto.Response meu() {
        Discente d = repository.findByLogin(UsuarioLogado.login())
                .orElseThrow(() -> new NaoEncontradoException("Discente do usuario", UsuarioLogado.login()));
        return DiscenteDto.Response.from(d, null);
    }

    @Transactional(readOnly = true)
    public List<StatusDto.HistoricoResponse> historico(Long id) {
        buscarEntidade(id);
        return historicoService.listar(id);
    }

    @Transactional
    public DiscenteDto.Response criar(DiscenteDto.Request req) {
        String matricula = req.matricula().trim();
        if (repository.existsByMatriculaIgnoreCase(matricula)) {
            throw new RegraNegocioException("Ja existe um discente com a matricula " + matricula);
        }
        CursoResumoDto curso = cursoAtivo(req.cursoId());
        Discente d = new Discente();
        d.setLogin(matricula); // login = matricula (o orquestrador cria o login no ms-autenticacao)
        preencher(d, req, curso);
        return DiscenteDto.Response.from(repository.save(d), curso);
    }

    @Transactional
    public DiscenteDto.Response atualizar(Long id, DiscenteDto.Request req) {
        Discente d = buscarEntidade(id);
        if (repository.existsByMatriculaIgnoreCaseAndIdNot(req.matricula().trim(), id)) {
            throw new RegraNegocioException("Ja existe um discente com a matricula " + req.matricula());
        }
        // Mantendo o mesmo curso, ele so precisa existir; trocando de curso, o novo precisa estar ativo
        CursoResumoDto curso = d.getCursoId().equals(req.cursoId()) ? cursoClient.buscar(req.cursoId())
                : cursoAtivo(req.cursoId());
        preencher(d, req, curso);
        return DiscenteDto.Response.from(repository.saveAndFlush(d), curso);
    }

    /**
     * Discente nao e excluido, so inativado (com motivo e historico).
     * O orquestrador do Gateway sincroniza o login no ms-autenticacao (discente inativo perde o acesso).
     */
    @Transactional
    public DiscenteDto.Response alterarStatus(Long id, Status novo, String motivo) {
        Discente d = buscarEntidade(id);
        if (d.getStatus() == novo) {
            throw new RegraNegocioException("O discente ja esta " + novo);
        }
        historicoService.registrar(id, d.getStatus(), novo, motivo);
        d.setStatus(novo);
        return DiscenteDto.Response.from(d, null);
    }

    private Discente buscarEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> new NaoEncontradoException("Discente", id));
    }

    /** Cadastros inativos nao recebem vinculos novos. */
    private CursoResumoDto cursoAtivo(Long cursoId) {
        CursoResumoDto curso = cursoClient.buscar(cursoId);
        if (curso.status() != Status.ATIVO) {
            throw new RegraNegocioException("O curso " + curso.sigla() + " esta inativo");
        }
        return curso;
    }

    private void preencher(Discente d, DiscenteDto.Request req, CursoResumoDto curso) {
        d.setMatricula(req.matricula().trim());
        d.setNome(req.nome().trim());
        d.setEmail(req.email().trim());
        d.setTelefone(req.telefone().trim());
        d.setCursoId(curso.id());
        d.setCursoSigla(curso.sigla());
        d.setCursoDescricao(curso.descricao());
    }
}
