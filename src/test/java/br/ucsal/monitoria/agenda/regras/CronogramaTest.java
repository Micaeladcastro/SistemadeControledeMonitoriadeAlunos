package br.ucsal.monitoria.agenda.regras;

import br.ucsal.monitoria.agenda.entity.TipoAlteracao;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CronogramaTest {

    // 2026-11-02 e uma segunda-feira
    private static final LocalDate SEG = LocalDate.of(2026, 11, 2);
    private static final Cronograma.Horario SEGUNDA = new Cronograma.Horario(DayOfWeek.MONDAY, LocalTime.of(19, 0), LocalTime.of(20, 40));
    private static final Cronograma.Horario QUARTA = new Cronograma.Horario(DayOfWeek.WEDNESDAY, LocalTime.of(19, 0), LocalTime.of(20, 40));

    private static Cronograma.Definicao def(List<Cronograma.Bloqueio> bloqueios, List<Cronograma.Alteracao> alteracoes) {
        return new Cronograma.Definicao(SEG, SEG.plusDays(13), List.of(SEGUNDA, QUARTA), bloqueios, alteracoes);
    }

    @Test
    void geraAulasRegularesSomenteDentroDoPeriodo() {
        List<Aula> aulas = Cronograma.gerar(def(List.of(), List.of()), SEG.minusDays(7), SEG.plusDays(30));
        assertThat(aulas).extracting(Aula::data)
                .containsExactly(SEG, SEG.plusDays(2), SEG.plusDays(7), SEG.plusDays(9));
        assertThat(aulas).allMatch(a -> a.situacao() == Aula.SituacaoAula.NORMAL);
    }

    @Test
    void diaSemAulaECancelamentoNaoContamParaFrequencia() {
        var feriado = new Cronograma.Bloqueio(SEG, SEG, "Feriado");
        var cancelamento = new Cronograma.Alteracao(TipoAlteracao.CANCELAMENTO, SEG.plusDays(2), LocalTime.of(19, 0),
                LocalTime.of(20, 40), "Professor ausente");
        List<Aula> aulas = Cronograma.gerar(def(List.of(feriado), List.of(cancelamento)), SEG, SEG.plusDays(2));

        assertThat(aulas).extracting(Aula::situacao)
                .containsExactly(Aula.SituacaoAula.SEM_AULA, Aula.SituacaoAula.CANCELADA);
        assertThat(aulas).noneMatch(Aula::contaParaFrequencia);
        assertThat(aulas.get(1).observacao()).isEqualTo("Professor ausente");
    }

    @Test
    void reposicaoEntraNoCronogramaMesmoAposOFimDoPeriodo() {
        var reposicao = new Cronograma.Alteracao(TipoAlteracao.REPOSICAO, SEG.plusDays(20), LocalTime.of(8, 0),
                LocalTime.of(9, 40), null);
        List<Aula> aulas = Cronograma.gerarCompleto(def(List.of(), List.of(reposicao)));

        assertThat(aulas).hasSize(5);
        Aula ultima = aulas.get(4);
        assertThat(ultima.situacao()).isEqualTo(Aula.SituacaoAula.REPOSICAO);
        assertThat(ultima.contaParaFrequencia()).isTrue();
    }

    @Test
    void aulasDoMesmoDiaFicamEmOrdemDeHorario() {
        var manha = new Cronograma.Horario(DayOfWeek.MONDAY, LocalTime.of(7, 0), LocalTime.of(8, 40));
        var d = new Cronograma.Definicao(SEG, SEG, List.of(SEGUNDA, manha), List.of(), List.of());
        assertThat(Cronograma.gerar(d, SEG, SEG)).extracting(Aula::horaInicio)
                .containsExactly(LocalTime.of(7, 0), LocalTime.of(19, 0));
    }
}
