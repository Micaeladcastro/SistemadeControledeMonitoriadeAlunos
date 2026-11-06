package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.entity.AlteracaoCronograma;
import br.ucsal.monitoria.agenda.entity.DiaSemAula;
import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import br.ucsal.monitoria.agenda.regras.Cronograma;
import br.ucsal.monitoria.agenda.repository.AlteracaoCronogramaRepository;
import br.ucsal.monitoria.agenda.repository.DiaSemAulaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Converte os registros do banco na {@link Cronograma.Definicao} usada pelas regras de negocio. */
@Service
@RequiredArgsConstructor
public class CronogramaService {

    private final DiaSemAulaRepository diaSemAulaRepository;
    private final AlteracaoCronogramaRepository alteracaoRepository;
    private final AgendaContexto contexto;

    public Cronograma.Definicao definicao(DisciplinaEstudante d) {
        return definicao(d, diaSemAulaRepository.findByUsuarioIdOrderByDataInicioAsc(contexto.usuarioId()),
                alteracaoRepository.findByDisciplinaIdOrderByDataAscHoraInicioAsc(d.getId()));
    }

    /** Definicoes de varias disciplinas com apenas duas consultas. */
    public Map<Long, Cronograma.Definicao> definicoes(Collection<DisciplinaEstudante> disciplinas) {
        if (disciplinas.isEmpty()) {
            return Map.of();
        }
        List<DiaSemAula> bloqueios = diaSemAulaRepository.findByUsuarioIdOrderByDataInicioAsc(contexto.usuarioId());
        Map<Long, List<AlteracaoCronograma>> alteracoes = alteracaoRepository
                .findByDisciplinaIdIn(disciplinas.stream().map(DisciplinaEstudante::getId).toList()).stream()
                .collect(Collectors.groupingBy(a -> a.getDisciplina().getId()));
        return disciplinas.stream().collect(Collectors.toMap(DisciplinaEstudante::getId,
                d -> definicao(d, bloqueios, alteracoes.getOrDefault(d.getId(), List.of()))));
    }

    public static Cronograma.Definicao definicao(DisciplinaEstudante d, List<DiaSemAula> bloqueios,
                                                 List<AlteracaoCronograma> alteracoes) {
        return new Cronograma.Definicao(d.getDataInicio(), d.getDataFim(),
                d.getHorarios().stream()
                        .map(h -> new Cronograma.Horario(h.getDiaSemana(), h.getHoraInicio(), h.getHoraFim())).toList(),
                bloqueios.stream()
                        .map(b -> new Cronograma.Bloqueio(b.getDataInicio(), b.getDataFim(), b.getDescricao())).toList(),
                alteracoes.stream()
                        .map(a -> new Cronograma.Alteracao(a.getTipo(), a.getData(), a.getHoraInicio(), a.getHoraFim(),
                                a.getMotivo())).toList());
    }
}
