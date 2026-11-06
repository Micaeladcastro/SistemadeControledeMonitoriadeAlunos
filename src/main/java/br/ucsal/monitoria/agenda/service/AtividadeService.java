package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.dto.AtividadeDto;
import br.ucsal.monitoria.agenda.entity.Atividade;
import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import br.ucsal.monitoria.agenda.entity.StatusAtividade;
import br.ucsal.monitoria.agenda.regras.CalculadoraNotas;
import br.ucsal.monitoria.agenda.repository.AtividadeRepository;
import br.ucsal.monitoria.exception.NaoEncontradoException;
import br.ucsal.monitoria.exception.RegraNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** RF13, RF14, RF15, RF16, RN05, RN06, RN07. */
@Service
@RequiredArgsConstructor
public class AtividadeService {

    private static final LocalDate DATA_MINIMA = LocalDate.of(2000, 1, 1);
    private static final LocalDate DATA_MAXIMA = LocalDate.of(2100, 12, 31);

    private final AtividadeRepository repository;
    private final DisciplinaEstudanteService disciplinaService;
    private final AgendaContexto contexto;

    @Transactional(readOnly = true)
    public List<AtividadeDto.Response> listar(Long disciplinaId, StatusAtividade status, LocalDate inicio, LocalDate fim,
                                              Boolean atrasadas) {
        LocalDate hoje = contexto.hoje();
        return repository.buscar(contexto.usuarioId(), disciplinaId, status, inicio, fim).stream()
                .filter(a -> atrasadas == null || a.isAtrasada(hoje) == atrasadas)
                .map(a -> AtividadeDto.Response.from(a, hoje)).toList();
    }

    @Transactional(readOnly = true)
    public AtividadeDto.Response buscar(Long id) {
        return AtividadeDto.Response.from(buscarEntidade(id), contexto.hoje());
    }

    private Atividade buscarEntidade(Long id) {
        return repository.findByIdAndDisciplinaUsuarioId(id, contexto.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Atividade", id));
    }

    @Transactional
    public AtividadeDto.Response criar(AtividadeDto.Request req) {
        Atividade a = new Atividade();
        preencher(a, req);
        return AtividadeDto.Response.from(repository.save(a), contexto.hoje());
    }

    @Transactional
    public AtividadeDto.Response atualizar(Long id, AtividadeDto.Request req) {
        Atividade a = buscarEntidade(id);
        preencher(a, req);
        return AtividadeDto.Response.from(a, contexto.hoje());
    }

    /** RF15: alterna entre PENDENTE e CONCLUIDA. */
    @Transactional
    public AtividadeDto.Response alterarStatus(Long id, StatusAtividade status) {
        Atividade a = buscarEntidade(id);
        aplicarStatus(a, status);
        return AtividadeDto.Response.from(a, contexto.hoje());
    }

    /** RF16: registra, corrige ou apaga (nota = null) a nota obtida. */
    @Transactional
    public AtividadeDto.Response lancarNota(Long id, BigDecimal nota) {
        Atividade a = buscarEntidade(id);
        CalculadoraNotas.validarNota(nota, a.getDisciplina().getNotaMaxima());
        a.setNota(nota);
        return AtividadeDto.Response.from(a, contexto.hoje());
    }

    @Transactional
    public void excluir(Long id) {
        repository.delete(buscarEntidade(id));
    }

    private void preencher(Atividade a, AtividadeDto.Request req) {
        DisciplinaEstudante d = disciplinaService.buscarEntidade(req.disciplinaId());
        // RN06: data de realizacao/entrega obrigatoria e valida
        if (req.dataEntrega().isBefore(DATA_MINIMA) || req.dataEntrega().isAfter(DATA_MAXIMA)) {
            throw new RegraNegocioException("Data de realizacao ou entrega invalida: " + req.dataEntrega());
        }
        CalculadoraNotas.validarNota(req.nota(), d.getNotaMaxima()); // RN05
        a.setDisciplina(d);
        a.setTipo(req.tipo());
        a.setTitulo(req.titulo().trim());
        a.setDescricao(req.descricao() == null || req.descricao().isBlank() ? null : req.descricao().trim());
        a.setDataEntrega(req.dataEntrega());
        a.setPeso(Objects.requireNonNullElse(req.peso(), BigDecimal.ONE));
        a.setNota(req.nota());
        aplicarStatus(a, Objects.requireNonNullElse(req.status(), a.getStatus() != null ? a.getStatus()
                : StatusAtividade.PENDENTE));
    }

    private static void aplicarStatus(Atividade a, StatusAtividade status) {
        if (status == StatusAtividade.CONCLUIDA && a.getStatus() != StatusAtividade.CONCLUIDA) {
            a.setDataConclusao(LocalDateTime.now());
        } else if (status == StatusAtividade.PENDENTE) {
            a.setDataConclusao(null);
        }
        a.setStatus(status);
    }
}
