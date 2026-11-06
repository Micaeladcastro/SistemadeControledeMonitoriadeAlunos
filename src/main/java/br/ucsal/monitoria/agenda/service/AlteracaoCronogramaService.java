package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.dto.CalendarioDto;
import br.ucsal.monitoria.agenda.entity.AlteracaoCronograma;
import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import br.ucsal.monitoria.agenda.entity.TipoAlteracao;
import br.ucsal.monitoria.agenda.regras.Aula;
import br.ucsal.monitoria.agenda.regras.Cronograma;
import br.ucsal.monitoria.agenda.repository.AlteracaoCronogramaRepository;
import br.ucsal.monitoria.agenda.repository.RegistroPresencaRepository;
import br.ucsal.monitoria.exception.NaoEncontradoException;
import br.ucsal.monitoria.exception.RegraNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** RF08: cancelamentos e reposicoes de aulas. */
@Service
@RequiredArgsConstructor
public class AlteracaoCronogramaService {

    private final AlteracaoCronogramaRepository repository;
    private final RegistroPresencaRepository presencaRepository;
    private final DisciplinaEstudanteService disciplinaService;
    private final CronogramaService cronogramaService;
    private final AgendaContexto contexto;

    @Transactional(readOnly = true)
    public List<CalendarioDto.AlteracaoResponse> listar(Long disciplinaId) {
        DisciplinaEstudante d = disciplinaService.buscarEntidade(disciplinaId);
        return repository.findByDisciplinaIdOrderByDataAscHoraInicioAsc(d.getId()).stream()
                .map(CalendarioDto.AlteracaoResponse::from).toList();
    }

    /** Pode gerar mais de um registro: cancelar um dia sem informar o horario cancela todas as aulas do dia. */
    @Transactional
    public List<CalendarioDto.AlteracaoResponse> criar(Long disciplinaId, CalendarioDto.AlteracaoRequest req) {
        DisciplinaEstudante d = disciplinaService.buscarEntidade(disciplinaId);
        Cronograma.Definicao def = cronogramaService.definicao(d);
        List<AlteracaoCronograma> criadas = req.tipo() == TipoAlteracao.CANCELAMENTO
                ? cancelar(d, def, req) : repor(d, def, req);
        return repository.saveAll(criadas).stream().map(CalendarioDto.AlteracaoResponse::from).toList();
    }

    private List<AlteracaoCronograma> cancelar(DisciplinaEstudante d, Cronograma.Definicao def,
                                               CalendarioDto.AlteracaoRequest req) {
        List<Aula> alvo = Cronograma.gerar(def, req.data(), req.data()).stream()
                .filter(a -> a.situacao() == Aula.SituacaoAula.NORMAL)
                .filter(a -> req.horaInicio() == null || a.horaInicio().equals(req.horaInicio()))
                .toList();
        if (alvo.isEmpty()) {
            throw new RegraNegocioException("Nao ha aula prevista (e ainda nao cancelada) em " + req.data()
                    + (req.horaInicio() != null ? " as " + req.horaInicio() : ""));
        }
        List<AlteracaoCronograma> criadas = new ArrayList<>();
        for (Aula a : alvo) {
            criadas.add(nova(d, TipoAlteracao.CANCELAMENTO, a, req.motivo()));
            // RN02: a aula cancelada deixa de contar; remove o registro de presenca que existia
            presencaRepository.findByDisciplinaIdAndDataAndHoraInicio(d.getId(), a.data(), a.horaInicio())
                    .ifPresent(presencaRepository::delete);
        }
        return criadas;
    }

    private List<AlteracaoCronograma> repor(DisciplinaEstudante d, Cronograma.Definicao def,
                                            CalendarioDto.AlteracaoRequest req) {
        if (req.horaInicio() == null || req.horaFim() == null) {
            throw new RegraNegocioException("Informe horaInicio e horaFim da aula de reposicao");
        }
        if (!req.horaFim().isAfter(req.horaInicio())) {
            throw new RegraNegocioException("A hora de termino deve ser depois da hora de inicio");
        }
        if (Cronograma.bloqueio(def, req.data()).isPresent()) {
            throw new RegraNegocioException("A data " + req.data() + " esta cadastrada como dia sem aula");
        }
        boolean conflito = Cronograma.gerar(def, req.data(), req.data()).stream()
                .filter(Aula::contaParaFrequencia)
                .anyMatch(a -> a.horaInicio().isBefore(req.horaFim()) && req.horaInicio().isBefore(a.horaFim()));
        if (conflito) {
            throw new RegraNegocioException("Ja existe uma aula desta disciplina nesse horario");
        }
        Aula aula = new Aula(req.data(), req.horaInicio(), req.horaFim(), Aula.SituacaoAula.REPOSICAO, null);
        return List.of(nova(d, TipoAlteracao.REPOSICAO, aula, req.motivo()));
    }

    private static AlteracaoCronograma nova(DisciplinaEstudante d, TipoAlteracao tipo, Aula a, String motivo) {
        AlteracaoCronograma alt = new AlteracaoCronograma();
        alt.setDisciplina(d);
        alt.setTipo(tipo);
        alt.setData(a.data());
        alt.setHoraInicio(a.horaInicio());
        alt.setHoraFim(a.horaFim());
        alt.setMotivo(motivo == null || motivo.isBlank() ? null : motivo.trim());
        return alt;
    }

    /** Desfaz a alteracao. Ao remover uma reposicao, o registro de presenca dela tambem e removido. */
    @Transactional
    public void excluir(Long id) {
        AlteracaoCronograma alt = repository.findByIdAndDisciplinaUsuarioId(id, contexto.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Alteracao de cronograma", id));
        if (alt.getTipo() == TipoAlteracao.REPOSICAO) {
            presencaRepository.findByDisciplinaIdAndDataAndHoraInicio(alt.getDisciplina().getId(), alt.getData(),
                    alt.getHoraInicio()).ifPresent(presencaRepository::delete);
        }
        repository.delete(alt);
    }
}
