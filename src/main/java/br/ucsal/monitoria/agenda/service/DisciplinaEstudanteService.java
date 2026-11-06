package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.dto.DisciplinaEstudanteDto;
import br.ucsal.monitoria.agenda.entity.ContagemFrequencia;
import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import br.ucsal.monitoria.agenda.entity.HorarioAula;
import br.ucsal.monitoria.agenda.repository.AtividadeRepository;
import br.ucsal.monitoria.agenda.repository.DisciplinaEstudanteRepository;
import br.ucsal.monitoria.exception.NaoEncontradoException;
import br.ucsal.monitoria.exception.RegraNegocioException;
import br.ucsal.monitoria.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** RF02, RF03, RF04, RN01, RNF06. */
@Service
@RequiredArgsConstructor
public class DisciplinaEstudanteService {

    private static final BigDecimal FREQUENCIA_PADRAO = BigDecimal.valueOf(75);
    private static final BigDecimal NOTA_MAXIMA_PADRAO = BigDecimal.TEN;
    private static final BigDecimal MEDIA_PADRAO = BigDecimal.valueOf(6);

    private final DisciplinaEstudanteRepository repository;
    private final AtividadeRepository atividadeRepository;
    private final UsuarioRepository usuarioRepository;
    private final AgendaContexto contexto;

    @Transactional(readOnly = true)
    public List<DisciplinaEstudanteDto.Response> listar() {
        return repository.findByUsuarioIdOrderByNomeAsc(contexto.usuarioId()).stream()
                .map(DisciplinaEstudanteDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public DisciplinaEstudanteDto.Response buscar(Long id) {
        return DisciplinaEstudanteDto.Response.from(buscarEntidade(id));
    }

    /** Busca a disciplina somente entre as do usuario logado: de outro estudante, responde 404 (RNF04). */
    public DisciplinaEstudante buscarEntidade(Long id) {
        return repository.findByIdAndUsuarioId(id, contexto.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Disciplina", id));
    }

    /** RF04: grade horaria semanal com todas as disciplinas, ordenada por dia e horario. */
    @Transactional(readOnly = true)
    public List<DisciplinaEstudanteDto.GradeItem> gradeHoraria() {
        return repository.findByUsuarioIdOrderByNomeAsc(contexto.usuarioId()).stream()
                .flatMap(d -> d.getHorarios().stream().map(h -> new DisciplinaEstudanteDto.GradeItem(h.getDiaSemana(),
                        h.getHoraInicio(), h.getHoraFim(), d.getId(), d.getNome(), d.getProfessor(), d.getDataInicio(),
                        d.getDataFim())))
                .sorted(Comparator.comparing(DisciplinaEstudanteDto.GradeItem::diaSemana)
                        .thenComparing(DisciplinaEstudanteDto.GradeItem::horaInicio))
                .toList();
    }

    @Transactional
    public DisciplinaEstudanteDto.Response criar(DisciplinaEstudanteDto.Request req) {
        DisciplinaEstudante d = new DisciplinaEstudante();
        d.setUsuario(usuarioRepository.getReferenceById(contexto.usuarioId()));
        preencher(d, req);
        return DisciplinaEstudanteDto.Response.from(repository.save(d));
    }

    @Transactional
    public DisciplinaEstudanteDto.Response atualizar(Long id, DisciplinaEstudanteDto.Request req) {
        DisciplinaEstudante d = buscarEntidade(id);
        preencher(d, req);
        repository.flush(); // garante que os novos horarios recebam id antes de montar a resposta
        return DisciplinaEstudanteDto.Response.from(d);
    }

    /** Exclui a disciplina com horarios, alteracoes, presencas e atividades (ON DELETE CASCADE). */
    @Transactional
    public void excluir(Long id) {
        repository.delete(buscarEntidade(id));
    }

    private void preencher(DisciplinaEstudante d, DisciplinaEstudanteDto.Request req) {
        validar(d, req);
        d.setNome(req.nome().trim());
        d.setProfessor(req.professor().trim());
        d.setCargaHoraria(req.cargaHoraria());
        d.setDataInicio(req.dataInicio());
        d.setDataFim(req.dataFim());
        d.setFrequenciaMinima(Objects.requireNonNullElse(req.frequenciaMinima(), FREQUENCIA_PADRAO));
        d.setContagemFrequencia(Objects.requireNonNullElse(req.contagemFrequencia(), ContagemFrequencia.POR_HORA_AULA));
        d.setDuracaoHoraAula(Objects.requireNonNullElse(req.duracaoHoraAula(), 60));
        d.setNotaMaxima(notaMaxima(req));
        d.setMediaAprovacao(mediaAprovacao(req));

        // Mantem os horarios iguais (preserva ids) e troca apenas o que mudou
        List<DisciplinaEstudanteDto.HorarioRequest> novos = req.horarios();
        d.getHorarios().removeIf(h -> novos.stream().noneMatch(n -> mesmoHorario(h, n)));
        novos.stream()
                .filter(n -> d.getHorarios().stream().noneMatch(h -> mesmoHorario(h, n)))
                .forEach(n -> {
                    HorarioAula h = new HorarioAula(n.diaSemana(), n.horaInicio(), n.horaFim());
                    h.setDisciplina(d);
                    d.getHorarios().add(h);
                });
        d.getHorarios().sort(Comparator.comparing(HorarioAula::getDiaSemana).thenComparing(HorarioAula::getHoraInicio));
    }

    private static boolean mesmoHorario(HorarioAula h, DisciplinaEstudanteDto.HorarioRequest n) {
        return h.getDiaSemana() == n.diaSemana() && h.getHoraInicio().equals(n.horaInicio())
                && h.getHoraFim().equals(n.horaFim());
    }

    private static BigDecimal notaMaxima(DisciplinaEstudanteDto.Request req) {
        return Objects.requireNonNullElse(req.notaMaxima(), NOTA_MAXIMA_PADRAO);
    }

    /** Sem media informada: 6 na escala 0-10, ou 60% da nota maxima em outras escalas. */
    private static BigDecimal mediaAprovacao(DisciplinaEstudanteDto.Request req) {
        if (req.mediaAprovacao() != null) {
            return req.mediaAprovacao();
        }
        BigDecimal max = notaMaxima(req);
        return max.compareTo(NOTA_MAXIMA_PADRAO) == 0 ? MEDIA_PADRAO
                : max.multiply(BigDecimal.valueOf(0.6)).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /** RNF06: impede registros inconsistentes. */
    private void validar(DisciplinaEstudante atual, DisciplinaEstudanteDto.Request req) {
        if (req.cargaHoraria() == null || req.cargaHoraria() <= 0) { // RN01
            throw new RegraNegocioException("A carga horaria deve ser maior que zero");
        }
        if (req.dataFim().isBefore(req.dataInicio())) {
            throw new RegraNegocioException("A data de termino deve ser igual ou posterior a data de inicio");
        }
        if (mediaAprovacao(req).compareTo(notaMaxima(req)) > 0) {
            throw new RegraNegocioException("A media de aprovacao nao pode ser maior que a nota maxima");
        }
        List<DisciplinaEstudanteDto.HorarioRequest> horarios = req.horarios();
        for (int i = 0; i < horarios.size(); i++) {
            var h = horarios.get(i);
            if (!h.horaFim().isAfter(h.horaInicio())) {
                throw new RegraNegocioException("Horario invalido em " + h.diaSemana()
                        + ": a hora de termino deve ser depois da hora de inicio");
            }
            for (int j = i + 1; j < horarios.size(); j++) {
                if (sobrepoe(h, horarios.get(j))) {
                    throw new RegraNegocioException("Os horarios de " + h.diaSemana() + " estao sobrepostos");
                }
            }
        }
        // Conflito com outra disciplina do estudante no mesmo periodo
        for (DisciplinaEstudante outra : repository.findByUsuarioIdOrderByNomeAsc(contexto.usuarioId())) {
            if (outra.getId().equals(atual.getId())
                    || outra.getDataFim().isBefore(req.dataInicio()) || outra.getDataInicio().isAfter(req.dataFim())) {
                continue;
            }
            for (HorarioAula ho : outra.getHorarios()) {
                var existente = new DisciplinaEstudanteDto.HorarioRequest(ho.getDiaSemana(), ho.getHoraInicio(), ho.getHoraFim());
                if (horarios.stream().anyMatch(h -> sobrepoe(h, existente))) {
                    throw new RegraNegocioException("Conflito de horario com a disciplina \"" + outra.getNome() + "\" ("
                            + ho.getDiaSemana() + " " + ho.getHoraInicio() + "-" + ho.getHoraFim() + ")");
                }
            }
        }
        // RN05: a escala nao pode ser reduzida abaixo de notas ja lancadas
        if (atual.getId() != null) {
            BigDecimal max = notaMaxima(req);
            boolean notaForaDaEscala = atividadeRepository.findByDisciplinaIdOrderByDataEntregaAsc(atual.getId()).stream()
                    .anyMatch(a -> a.getNota() != null && a.getNota().compareTo(max) > 0);
            if (notaForaDaEscala) {
                throw new RegraNegocioException("Ha notas lancadas maiores que a nova nota maxima. Ajuste as notas antes");
            }
        }
    }

    private static boolean sobrepoe(DisciplinaEstudanteDto.HorarioRequest a, DisciplinaEstudanteDto.HorarioRequest b) {
        return a.diaSemana() == b.diaSemana()
                && a.horaInicio().isBefore(b.horaFim()) && b.horaInicio().isBefore(a.horaFim());
    }
}
