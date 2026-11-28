package br.ucsal.monitoria.disciplina.service;

import br.ucsal.monitoria.disciplina.client.CursoClient;
import br.ucsal.monitoria.disciplina.client.DocenteClient;
import br.ucsal.monitoria.disciplina.client.MonitoriaClient;
import br.ucsal.monitoria.disciplina.dto.CursoResumoDto;
import br.ucsal.monitoria.disciplina.dto.DisciplinaDto;
import br.ucsal.monitoria.disciplina.dto.DocenteResumoDto;
import br.ucsal.monitoria.disciplina.dto.StatusDto;
import br.ucsal.monitoria.disciplina.exception.AcessoNegadoException;
import br.ucsal.monitoria.disciplina.exception.NaoEncontradoException;
import br.ucsal.monitoria.disciplina.exception.RegraNegocioException;
import br.ucsal.monitoria.disciplina.model.Disciplina;
import br.ucsal.monitoria.disciplina.model.Status;
import br.ucsal.monitoria.disciplina.repository.DisciplinaRepository;
import br.ucsal.monitoria.disciplina.security.UsuarioLogado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** Disciplinas que o docente (colaborador) leciona. Cada docente so mexe nas suas; o administrador ve todas. */
@Service
public class DisciplinaService {

    private final DisciplinaRepository repository;
    private final HistoricoService historicoService;
    private final CursoClient cursoClient;
    private final DocenteClient docenteClient;
    private final MonitoriaClient monitoriaClient;

    public DisciplinaService(DisciplinaRepository repository, HistoricoService historicoService, CursoClient cursoClient,
                             DocenteClient docenteClient, MonitoriaClient monitoriaClient) {
        this.repository = repository;
        this.historicoService = historicoService;
        this.cursoClient = cursoClient;
        this.docenteClient = docenteClient;
        this.monitoriaClient = monitoriaClient;
    }

    /** Administrador ve todas; colaborador ve apenas as que leciona. Filtros opcionais: curso, docente e status. */
    @Transactional(readOnly = true)
    public List<DisciplinaDto.Response> listar(Long cursoId, Long docenteId, Status status) {
        var lista = UsuarioLogado.isAdmin() ? repository.findAllByOrderByDescricaoAsc()
                : repository.findByDocenteLoginOrderByDescricaoAsc(UsuarioLogado.login());
        lista = lista.stream()
                .filter(d -> cursoId == null || d.getCursoId().equals(cursoId))
                .filter(d -> docenteId == null || d.getDocenteId().equals(docenteId))
                .filter(d -> status == null || d.getStatus() == status)
                .toList();
        if (lista.isEmpty()) {
            return List.of();
        }
        Map<Long, String> siglas = cursoClient.siglasPorId(); // uma unica chamada ao ms-curso
        return lista.stream().map(d -> DisciplinaDto.Response.from(d, siglas.get(d.getCursoId()))).toList();
    }

    @Transactional(readOnly = true)
    public DisciplinaDto.Response buscar(Long id) {
        Disciplina d = buscarComPermissao(id);
        return DisciplinaDto.Response.from(d, cursoClient.siglasPorId().get(d.getCursoId()));
    }

    @Transactional(readOnly = true)
    public List<StatusDto.HistoricoResponse> historico(Long id) {
        buscarComPermissao(id);
        return historicoService.listar(id);
    }

    @Transactional
    public DisciplinaDto.Response criar(DisciplinaDto.Request req) {
        DocenteResumoDto docente = docenteClient.docenteLogado(); // preenchido automaticamente
        CursoResumoDto curso = cursoAtivo(req.cursoId());
        if (repository.existsByCursoIdAndSiglaIgnoreCase(curso.id(), req.sigla().trim())) {
            throw new RegraNegocioException("Ja existe uma disciplina com a sigla " + req.sigla() + " neste curso");
        }
        Disciplina d = new Disciplina();
        d.setDocenteId(docente.id());
        d.setDocenteNome(docente.nome());
        d.setDocenteLogin(UsuarioLogado.login());
        preencher(d, req, curso);
        return DisciplinaDto.Response.from(repository.save(d), curso.sigla());
    }

    @Transactional
    public DisciplinaDto.Response atualizar(Long id, DisciplinaDto.Request req) {
        Disciplina d = buscarComPermissao(id);
        // Mantendo o mesmo curso, ele so precisa existir; trocando de curso, o novo precisa estar ativo
        CursoResumoDto curso = d.getCursoId().equals(req.cursoId()) ? cursoClient.buscar(req.cursoId())
                : cursoAtivo(req.cursoId());
        if (repository.existsByCursoIdAndSiglaIgnoreCaseAndIdNot(curso.id(), req.sigla().trim(), id)) {
            throw new RegraNegocioException("Ja existe uma disciplina com a sigla " + req.sigla() + " neste curso");
        }
        preencher(d, req, curso);
        return DisciplinaDto.Response.from(repository.saveAndFlush(d), curso.sigla());
    }

    @Transactional
    public DisciplinaDto.Response alterarStatus(Long id, Status novo, String motivo) {
        Disciplina d = buscarComPermissao(id);
        if (d.getStatus() == novo) {
            throw new RegraNegocioException("A disciplina ja esta " + novo);
        }
        historicoService.registrar(id, d.getStatus(), novo, motivo);
        d.setStatus(novo);
        return DisciplinaDto.Response.from(d, null);
    }

    /** So exclui se nao houver historico (alteracoes de status ou monitorias no ms-monitoria). */
    @Transactional
    public void excluir(Long id) {
        Disciplina d = buscarComPermissao(id);
        if (historicoService.possuiHistorico(id) || monitoriaClient.existeMonitoria(id)) {
            throw new RegraNegocioException("A disciplina possui historico vinculado e nao pode ser excluida. Inative-a.");
        }
        repository.delete(d);
    }

    /** O administrador acessa qualquer disciplina; o colaborador, somente as que ele leciona. */
    private Disciplina buscarComPermissao(Long id) {
        Disciplina d = repository.findById(id).orElseThrow(() -> new NaoEncontradoException("Disciplina", id));
        if (!UsuarioLogado.isAdmin() && !d.getDocenteLogin().equals(UsuarioLogado.login())) {
            throw new AcessoNegadoException("Esta disciplina pertence a outro docente");
        }
        return d;
    }

    /** Cadastros inativos nao recebem vinculos novos. */
    private CursoResumoDto cursoAtivo(Long cursoId) {
        CursoResumoDto curso = cursoClient.buscar(cursoId);
        if (curso.status() != Status.ATIVO) {
            throw new RegraNegocioException("O curso " + curso.sigla() + " esta inativo");
        }
        return curso;
    }

    private void preencher(Disciplina d, DisciplinaDto.Request req, CursoResumoDto curso) {
        d.setSigla(req.sigla().trim());
        d.setDescricao(req.descricao().trim());
        d.setCargaHoraria(req.cargaHoraria());
        d.setCursoId(curso.id());
        d.setCursoSigla(curso.sigla());
    }
}
