package br.ucsal.monitoria.curso.service;

import br.ucsal.monitoria.curso.client.CentroAcademicoClient;
import br.ucsal.monitoria.curso.client.VinculosClient;
import br.ucsal.monitoria.curso.dto.CentroAcademicoResumoDto;
import br.ucsal.monitoria.curso.dto.CursoDto;
import br.ucsal.monitoria.curso.dto.StatusDto;
import br.ucsal.monitoria.curso.exception.NaoEncontradoException;
import br.ucsal.monitoria.curso.exception.RegraNegocioException;
import br.ucsal.monitoria.curso.model.Curso;
import br.ucsal.monitoria.curso.model.Status;
import br.ucsal.monitoria.curso.repository.CursoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Regras de negocio de Curso (as mesmas do monolito). */
@Service
public class CursoService {

    private final CursoRepository repository;
    private final HistoricoService historicoService;
    private final CentroAcademicoClient centroAcademicoClient;
    private final VinculosClient vinculosClient;

    public CursoService(CursoRepository repository, HistoricoService historicoService,
                        CentroAcademicoClient centroAcademicoClient, VinculosClient vinculosClient) {
        this.repository = repository;
        this.historicoService = historicoService;
        this.centroAcademicoClient = centroAcademicoClient;
        this.vinculosClient = vinculosClient;
    }

    /** Lista os cursos em ordem de descricao. Filtros opcionais: CA e status. */
    @Transactional(readOnly = true)
    public List<CursoDto.Response> listar(Long centroAcademicoId, Status status) {
        var lista = centroAcademicoId == null ? repository.findAllByOrderByDescricaoAsc()
                : repository.findByCentroAcademicoIdOrderByDescricaoAsc(centroAcademicoId);
        lista = lista.stream().filter(c -> status == null || c.getStatus() == status).toList();
        if (lista.isEmpty()) {
            return List.of();
        }
        Map<Long, CentroAcademicoResumoDto> cas = centroAcademicoClient.todosPorId(); // uma unica chamada
        return lista.stream().map(c -> CursoDto.Response.from(c, cas.get(c.getCentroAcademicoId()))).toList();
    }

    @Transactional(readOnly = true)
    public CursoDto.Response buscar(Long id) {
        Curso curso = buscarEntidade(id);
        return CursoDto.Response.from(curso, centroAcademicoClient.todosPorId().get(curso.getCentroAcademicoId()));
    }

    @Transactional(readOnly = true)
    public List<StatusDto.HistoricoResponse> historico(Long id) {
        buscarEntidade(id);
        return historicoService.listar(id);
    }

    @Transactional
    public CursoDto.Response criar(CursoDto.Request req) {
        CentroAcademicoResumoDto ca = caAtivo(req.centroAcademicoId());
        if (repository.existsByCentroAcademicoIdAndSiglaIgnoreCase(ca.id(), req.sigla().trim())) {
            throw new RegraNegocioException("Ja existe um curso com a sigla " + req.sigla() + " neste CA");
        }
        Curso curso = new Curso();
        preencher(curso, req, ca);
        return CursoDto.Response.from(repository.save(curso), ca);
    }

    @Transactional
    public CursoDto.Response atualizar(Long id, CursoDto.Request req) {
        Curso curso = buscarEntidade(id);
        // Mantendo o mesmo CA, ele so precisa existir; trocando de CA, o novo precisa estar ativo
        CentroAcademicoResumoDto ca = curso.getCentroAcademicoId().equals(req.centroAcademicoId())
                ? centroAcademicoClient.buscar(req.centroAcademicoId()) : caAtivo(req.centroAcademicoId());
        if (repository.existsByCentroAcademicoIdAndSiglaIgnoreCaseAndIdNot(ca.id(), req.sigla().trim(), id)) {
            throw new RegraNegocioException("Ja existe um curso com a sigla " + req.sigla() + " neste CA");
        }
        preencher(curso, req, ca);
        return CursoDto.Response.from(repository.saveAndFlush(curso), ca);
    }

    @Transactional
    public CursoDto.Response alterarStatus(Long id, Status novo, String motivo) {
        Curso curso = buscarEntidade(id);
        if (curso.getStatus() == novo) {
            throw new RegraNegocioException("O curso ja esta " + novo);
        }
        CentroAcademicoResumoDto ca = null;
        if (novo == Status.ATIVO) {
            ca = centroAcademicoClient.buscar(curso.getCentroAcademicoId());
            if (ca.status() != Status.ATIVO) {
                throw new RegraNegocioException("Nao e possivel ativar um curso de um CA inativo");
            }
        }
        historicoService.registrar(id, curso.getStatus(), novo, motivo);
        curso.setStatus(novo);
        return CursoDto.Response.from(curso, ca);
    }

    /**
     * So exclui se nao houver historico vinculado: alteracoes de status (neste servico),
     * disciplinas (ms-disciplina) ou discentes (ms-discente). Caso contrario, o curso deve ser inativado.
     */
    @Transactional
    public void excluir(Long id) {
        Curso curso = buscarEntidade(id);
        if (historicoService.possuiHistorico(id) || vinculosClient.existeDisciplina(id) || vinculosClient.existeDiscente(id)) {
            throw new RegraNegocioException("O curso possui historico vinculado e nao pode ser excluido. Inative-o.");
        }
        repository.delete(curso);
    }

    private Curso buscarEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> new NaoEncontradoException("Curso", id));
    }

    /** Cadastros inativos nao recebem vinculos novos. */
    private CentroAcademicoResumoDto caAtivo(Long id) {
        CentroAcademicoResumoDto ca = centroAcademicoClient.buscar(id);
        if (ca.status() != Status.ATIVO) {
            throw new RegraNegocioException("O Centro Academico " + ca.sigla() + " esta inativo");
        }
        return ca;
    }

    private void preencher(Curso curso, CursoDto.Request req, CentroAcademicoResumoDto ca) {
        curso.setSigla(req.sigla().trim());
        curso.setDescricao(req.descricao().trim());
        curso.setCoordenador(req.coordenador().trim());
        curso.setCentroAcademicoId(ca.id());
        curso.setCentroAcademicoSigla(ca.sigla());
        curso.setIesSigla(ca.iesSigla());
        curso.setTurnos(new HashSet<>(req.turnos()));
    }
}
