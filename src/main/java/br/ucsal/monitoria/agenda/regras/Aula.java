package br.ucsal.monitoria.agenda.regras;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

/** Uma aula do cronograma, ja considerando dias sem aula, cancelamentos e reposicoes. */
public record Aula(LocalDate data, LocalTime horaInicio, LocalTime horaFim, SituacaoAula situacao, String observacao) {

    public enum SituacaoAula {
        /** Aula regular prevista no horario semanal. */
        NORMAL,
        /** Aula extra de reposicao (RF08). */
        REPOSICAO,
        /** Aula regular cancelada (RF08). */
        CANCELADA,
        /** Aula regular que cai em feriado, recesso ou dia sem aula (RF06). */
        SEM_AULA
    }

    public long duracaoMinutos() {
        return Duration.between(horaInicio, horaFim).toMinutes();
    }

    /** RN02: aulas canceladas e dias sem aula nao entram no calculo de frequencia. */
    public boolean contaParaFrequencia() {
        return situacao == SituacaoAula.NORMAL || situacao == SituacaoAula.REPOSICAO;
    }

    /** Aula ja realizada (a data ja chegou) e que conta para a frequencia. */
    public boolean realizadaAte(LocalDate hoje) {
        return contaParaFrequencia() && !data.isAfter(hoje);
    }

    public ChaveAula chave() {
        return new ChaveAula(data, horaInicio);
    }

    /** Identifica uma aula de uma disciplina. */
    public record ChaveAula(LocalDate data, LocalTime horaInicio) {
    }
}
