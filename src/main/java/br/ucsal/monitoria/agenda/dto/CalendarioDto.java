package br.ucsal.monitoria.agenda.dto;

import br.ucsal.monitoria.agenda.entity.AlteracaoCronograma;
import br.ucsal.monitoria.agenda.entity.DiaSemAula;
import br.ucsal.monitoria.agenda.entity.TipoAlteracao;
import br.ucsal.monitoria.agenda.entity.TipoDiaSemAula;
import br.ucsal.monitoria.agenda.regras.Aula;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class CalendarioDto {

    private CalendarioDto() {
    }

    public enum Visao {
        MENSAL, SEMANAL, PERIODO
    }

    /** RF06. Sem dataFim, o registro vale somente para dataInicio. */
    public record DiaSemAulaRequest(@NotNull TipoDiaSemAula tipo, @NotBlank @Size(max = 200) String descricao,
                                    @NotNull LocalDate dataInicio, LocalDate dataFim) {
    }

    public record DiaSemAulaResponse(Long id, TipoDiaSemAula tipo, String descricao, LocalDate dataInicio, LocalDate dataFim) {

        public static DiaSemAulaResponse from(DiaSemAula d) {
            return new DiaSemAulaResponse(d.getId(), d.getTipo(), d.getDescricao(), d.getDataInicio(), d.getDataFim());
        }
    }

    /**
     * RF08. CANCELAMENTO: informe a data de uma aula prevista; sem horaInicio, todas as aulas do dia sao canceladas.
     * REPOSICAO: data, horaInicio e horaFim sao obrigatorios.
     */
    public record AlteracaoRequest(@NotNull TipoAlteracao tipo, @NotNull LocalDate data, LocalTime horaInicio,
                                   LocalTime horaFim, @Size(max = 300) String motivo) {
    }

    public record AlteracaoResponse(Long id, Long disciplinaId, TipoAlteracao tipo, LocalDate data, LocalTime horaInicio,
                                    LocalTime horaFim, String motivo) {

        public static AlteracaoResponse from(AlteracaoCronograma a) {
            return new AlteracaoResponse(a.getId(), a.getDisciplina().getId(), a.getTipo(), a.getData(),
                    a.getHoraInicio(), a.getHoraFim(), a.getMotivo());
        }
    }

    /** Uma aula no calendario. presente = null quando ainda nao ha registro de presenca/falta. */
    public record AulaResponse(Long disciplinaId, String disciplina, LocalDate data, LocalTime horaInicio,
                               LocalTime horaFim, Aula.SituacaoAula situacao, String observacao, Boolean presente,
                               Long registroPresencaId) {
    }

    public record Dia(LocalDate data, DayOfWeek diaSemana, boolean hoje, List<DiaSemAulaResponse> semAula,
                      List<AulaResponse> aulas, List<AtividadeDto.Response> atividades) {
    }

    public record Calendario(Visao visao, LocalDate inicio, LocalDate fim, List<Dia> dias) {
    }
}
