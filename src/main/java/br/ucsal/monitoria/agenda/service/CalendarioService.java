package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.dto.AtividadeDto;
import br.ucsal.monitoria.agenda.dto.CalendarioDto;
import br.ucsal.monitoria.agenda.entity.DiaSemAula;
import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import br.ucsal.monitoria.agenda.entity.RegistroPresenca;
import br.ucsal.monitoria.agenda.regras.Aula;
import br.ucsal.monitoria.agenda.regras.Cronograma;
import br.ucsal.monitoria.agenda.repository.AtividadeRepository;
import br.ucsal.monitoria.agenda.repository.DiaSemAulaRepository;
import br.ucsal.monitoria.agenda.repository.DisciplinaEstudanteRepository;
import br.ucsal.monitoria.agenda.repository.RegistroPresencaRepository;
import br.ucsal.monitoria.exception.RegraNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** RF05 / RF07: calendario mensal e semanal com aulas, dias sem aula e atividades (provas, trabalhos, prazos). */
@Service
@RequiredArgsConstructor
public class CalendarioService {

    private static final long MAXIMO_DIAS = 366;

    private final DisciplinaEstudanteRepository disciplinaRepository;
    private final DiaSemAulaRepository diaSemAulaRepository;
    private final RegistroPresencaRepository presencaRepository;
    private final AtividadeRepository atividadeRepository;
    private final CronogramaService cronogramaService;
    private final AgendaContexto contexto;

    /**
     * MENSAL: o mes inteiro da data de referencia. SEMANAL: de segunda a domingo da semana da data.
     * PERIODO: de inicio a fim.
     */
    @Transactional(readOnly = true)
    public CalendarioDto.Calendario calendario(CalendarioDto.Visao visao, LocalDate data, LocalDate inicio, LocalDate fim) {
        LocalDate hoje = contexto.hoje();
        LocalDate ref = data != null ? data : hoje;
        LocalDate de, ate;
        switch (visao) {
            case MENSAL -> {
                de = ref.withDayOfMonth(1);
                ate = ref.with(TemporalAdjusters.lastDayOfMonth());
            }
            case SEMANAL -> {
                de = ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                ate = de.plusDays(6);
            }
            default -> {
                if (inicio == null || fim == null) {
                    throw new RegraNegocioException("Na visao PERIODO informe inicio e fim");
                }
                de = inicio;
                ate = fim;
            }
        }
        if (ate.isBefore(de)) {
            throw new RegraNegocioException("O fim do periodo deve ser igual ou posterior ao inicio");
        }
        if (ChronoUnit.DAYS.between(de, ate) >= MAXIMO_DIAS) {
            throw new RegraNegocioException("O calendario pode mostrar no maximo " + MAXIMO_DIAS + " dias");
        }

        Long usuarioId = contexto.usuarioId();
        List<DisciplinaEstudante> disciplinas = disciplinaRepository.findByUsuarioIdOrderByNomeAsc(usuarioId);
        var definicoes = cronogramaService.definicoes(disciplinas);
        Map<Long, Map<Aula.ChaveAula, RegistroPresenca>> presencas = disciplinas.isEmpty() ? Map.of()
                : presencaRepository.findByDisciplinaIdIn(disciplinas.stream().map(DisciplinaEstudante::getId).toList())
                .stream().collect(Collectors.groupingBy(r -> r.getDisciplina().getId(),
                        Collectors.toMap(r -> new Aula.ChaveAula(r.getData(), r.getHoraInicio()), Function.identity(),
                                (a, b) -> b)));

        Map<LocalDate, List<CalendarioDto.AulaResponse>> aulasPorDia = new HashMap<>();
        for (DisciplinaEstudante d : disciplinas) {
            for (Aula a : Cronograma.gerar(definicoes.get(d.getId()), de, ate)) {
                aulasPorDia.computeIfAbsent(a.data(), k -> new ArrayList<>())
                        .add(FrequenciaService.paraResposta(d, a, presencas.getOrDefault(d.getId(), Map.of())));
            }
        }
        List<DiaSemAula> bloqueios = diaSemAulaRepository.buscarNoIntervalo(usuarioId, de, ate);
        Map<LocalDate, List<AtividadeDto.Response>> atividadesPorDia = atividadeRepository
                .buscar(usuarioId, null, null, de, ate).stream()
                .map(a -> AtividadeDto.Response.from(a, hoje))
                .collect(Collectors.groupingBy(AtividadeDto.Response::dataEntrega));

        List<CalendarioDto.Dia> dias = new ArrayList<>();
        for (LocalDate d = de; !d.isAfter(ate); d = d.plusDays(1)) {
            LocalDate dia = d;
            List<CalendarioDto.AulaResponse> aulas = aulasPorDia.getOrDefault(d, new ArrayList<>());
            aulas.sort(Comparator.comparing(CalendarioDto.AulaResponse::horaInicio));
            dias.add(new CalendarioDto.Dia(d, d.getDayOfWeek(), d.equals(hoje),
                    bloqueios.stream().filter(b -> b.abrange(dia)).map(CalendarioDto.DiaSemAulaResponse::from).toList(),
                    aulas, atividadesPorDia.getOrDefault(d, List.of())));
        }
        return new CalendarioDto.Calendario(visao, de, ate, dias);
    }
}
