package br.ucsal.monitoria.agenda.dto;

import br.ucsal.monitoria.agenda.entity.RegistroPresenca;
import br.ucsal.monitoria.agenda.regras.CalculadoraFrequencia;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public final class FrequenciaDto {

    private FrequenciaDto() {
    }

    /** RF09. horaInicio so e obrigatoria quando a disciplina tem mais de uma aula no mesmo dia. */
    public record PresencaRequest(@NotNull LocalDate data, LocalTime horaInicio, @NotNull Boolean presente) {
    }

    public record PresencaResponse(Long id, Long disciplinaId, LocalDate data, LocalTime horaInicio, boolean presente) {

        public static PresencaResponse from(RegistroPresenca r) {
            return new PresencaResponse(r.getId(), r.getDisciplina().getId(), r.getData(), r.getHoraInicio(),
                    r.isPresente());
        }
    }

    /** RF10/RF11/RF12. */
    public record Resumo(Long disciplinaId, String disciplina, CalculadoraFrequencia.Resumo frequencia) {
    }
}
