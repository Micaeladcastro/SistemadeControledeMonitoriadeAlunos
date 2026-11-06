package br.ucsal.monitoria.agenda.regras;

import br.ucsal.monitoria.agenda.entity.TipoAlteracao;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Monta o cronograma de aulas de uma disciplina (RF07/RF08) a partir do horario semanal,
 * do periodo letivo, dos dias sem aula (RF06) e das alteracoes (cancelamentos e reposicoes).
 * Classe pura, sem acesso a banco, para facilitar os testes unitarios (RNF10).
 */
public final class Cronograma {

    private Cronograma() {
    }

    public record Horario(DayOfWeek diaSemana, LocalTime horaInicio, LocalTime horaFim) {
    }

    public record Bloqueio(LocalDate inicio, LocalDate fim, String descricao) {
        boolean abrange(LocalDate data) {
            return !data.isBefore(inicio) && !data.isAfter(fim);
        }
    }

    public record Alteracao(TipoAlteracao tipo, LocalDate data, LocalTime horaInicio, LocalTime horaFim, String motivo) {
    }

    public record Definicao(LocalDate dataInicio, LocalDate dataFim, List<Horario> horarios,
                            List<Bloqueio> bloqueios, List<Alteracao> alteracoes) {
    }

    /** Aulas regulares previstas para uma data, sem considerar bloqueios nem alteracoes. */
    public static List<Horario> horariosDoDia(Definicao def, LocalDate data) {
        if (data.isBefore(def.dataInicio()) || data.isAfter(def.dataFim())) {
            return List.of();
        }
        return def.horarios().stream()
                .filter(h -> h.diaSemana() == data.getDayOfWeek())
                .sorted(Comparator.comparing(Horario::horaInicio))
                .toList();
    }

    /** Bloqueio (feriado/recesso/dia sem aula) que abrange a data, se houver. */
    public static Optional<Bloqueio> bloqueio(Definicao def, LocalDate data) {
        return def.bloqueios().stream().filter(b -> b.abrange(data)).findFirst();
    }

    /** Todas as aulas entre {@code de} e {@code ate} (inclusive), em ordem cronologica. */
    public static List<Aula> gerar(Definicao def, LocalDate de, LocalDate ate) {
        Map<Aula.ChaveAula, Alteracao> cancelamentos = def.alteracoes().stream()
                .filter(a -> a.tipo() == TipoAlteracao.CANCELAMENTO)
                .collect(Collectors.toMap(a -> new Aula.ChaveAula(a.data(), a.horaInicio()), Function.identity(),
                        (a, b) -> a));

        List<Aula> aulas = new ArrayList<>();
        LocalDate inicio = de.isAfter(def.dataInicio()) ? de : def.dataInicio();
        LocalDate fim = ate.isBefore(def.dataFim()) ? ate : def.dataFim();
        for (LocalDate d = inicio; !d.isAfter(fim); d = d.plusDays(1)) {
            List<Horario> doDia = horariosDoDia(def, d);
            if (doDia.isEmpty()) {
                continue;
            }
            Optional<Bloqueio> bloqueio = bloqueio(def, d);
            for (Horario h : doDia) {
                Alteracao cancelamento = cancelamentos.get(new Aula.ChaveAula(d, h.horaInicio()));
                if (bloqueio.isPresent()) {
                    aulas.add(new Aula(d, h.horaInicio(), h.horaFim(), Aula.SituacaoAula.SEM_AULA,
                            bloqueio.get().descricao()));
                } else if (cancelamento != null) {
                    aulas.add(new Aula(d, h.horaInicio(), h.horaFim(), Aula.SituacaoAula.CANCELADA,
                            cancelamento.motivo()));
                } else {
                    aulas.add(new Aula(d, h.horaInicio(), h.horaFim(), Aula.SituacaoAula.NORMAL, null));
                }
            }
        }
        // Reposicoes podem acontecer ate depois do fim do periodo letivo
        def.alteracoes().stream()
                .filter(a -> a.tipo() == TipoAlteracao.REPOSICAO)
                .filter(a -> !a.data().isBefore(de) && !a.data().isAfter(ate))
                .forEach(a -> aulas.add(new Aula(a.data(), a.horaInicio(), a.horaFim(), Aula.SituacaoAula.REPOSICAO,
                        a.motivo())));

        aulas.sort(Comparator.comparing(Aula::data).thenComparing(Aula::horaInicio));
        return aulas;
    }

    /** Cronograma completo: do inicio do periodo ate o fim (ou a ultima reposicao). */
    public static List<Aula> gerarCompleto(Definicao def) {
        LocalDate ate = def.alteracoes().stream().map(Alteracao::data)
                .filter(d -> d.isAfter(def.dataFim())).max(Comparator.naturalOrder()).orElse(def.dataFim());
        LocalDate de = def.alteracoes().stream().map(Alteracao::data)
                .filter(d -> d.isBefore(def.dataInicio())).min(Comparator.naturalOrder()).orElse(def.dataInicio());
        return gerar(def, de, ate);
    }
}
