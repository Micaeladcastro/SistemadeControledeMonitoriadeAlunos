package br.ucsal.monitoria.agenda.dto;

import br.ucsal.monitoria.agenda.entity.ContagemFrequencia;
import br.ucsal.monitoria.agenda.entity.DisciplinaEstudante;
import br.ucsal.monitoria.agenda.entity.HorarioAula;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class DisciplinaEstudanteDto {

    private DisciplinaEstudanteDto() {
    }

    public record HorarioRequest(@NotNull DayOfWeek diaSemana, @NotNull LocalTime horaInicio, @NotNull LocalTime horaFim) {
    }

    /** Campos opcionais assumem o padrao: frequencia minima 75%, hora-aula de 60 min, notas de 0 a 10 e media 6. */
    public record Request(
            @NotBlank @Size(max = 150) String nome,
            @NotBlank @Size(max = 150) String professor,
            @NotNull @Positive(message = "deve ser maior que zero") Integer cargaHoraria,
            @NotNull LocalDate dataInicio,
            @NotNull LocalDate dataFim,
            @DecimalMin(value = "0", inclusive = false) @DecimalMax("100") BigDecimal frequenciaMinima,
            ContagemFrequencia contagemFrequencia,
            @Min(1) @Max(240) Integer duracaoHoraAula,
            @DecimalMin(value = "0", inclusive = false) @Digits(integer = 4, fraction = 2) BigDecimal notaMaxima,
            @DecimalMin("0") @Digits(integer = 4, fraction = 2) BigDecimal mediaAprovacao,
            @NotEmpty(message = "informe ao menos um dia e horario de aula") List<@Valid @NotNull HorarioRequest> horarios) {
    }

    public record HorarioResponse(Long id, DayOfWeek diaSemana, LocalTime horaInicio, LocalTime horaFim, long duracaoMinutos) {

        static HorarioResponse from(HorarioAula h) {
            return new HorarioResponse(h.getId(), h.getDiaSemana(), h.getHoraInicio(), h.getHoraFim(), h.duracaoMinutos());
        }
    }

    public record Response(Long id, String nome, String professor, Integer cargaHoraria, LocalDate dataInicio,
                           LocalDate dataFim, BigDecimal frequenciaMinima, ContagemFrequencia contagemFrequencia,
                           Integer duracaoHoraAula, BigDecimal notaMaxima, BigDecimal mediaAprovacao,
                           List<HorarioResponse> horarios, LocalDateTime dataCadastro) {

        public static Response from(DisciplinaEstudante d) {
            return new Response(d.getId(), d.getNome(), d.getProfessor(), d.getCargaHoraria(), d.getDataInicio(),
                    d.getDataFim(), d.getFrequenciaMinima(), d.getContagemFrequencia(), d.getDuracaoHoraAula(),
                    d.getNotaMaxima(), d.getMediaAprovacao(),
                    d.getHorarios().stream().map(HorarioResponse::from).toList(), d.getDataCadastro());
        }
    }

    /** RF04: item da grade horaria semanal. */
    public record GradeItem(DayOfWeek diaSemana, LocalTime horaInicio, LocalTime horaFim, Long disciplinaId,
                            String disciplina, String professor, LocalDate dataInicio, LocalDate dataFim) {
    }
}
