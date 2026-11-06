package br.ucsal.monitoria.agenda.dto;

import br.ucsal.monitoria.agenda.entity.Atividade;
import br.ucsal.monitoria.agenda.entity.StatusAtividade;
import br.ucsal.monitoria.agenda.entity.TipoAtividade;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public final class AtividadeDto {

    private AtividadeDto() {
    }

    /** Situacao exibida ao estudante: ATRASADA = pendente com prazo vencido (RN07). */
    public enum Situacao {
        PENDENTE, CONCLUIDA, ATRASADA
    }

    public record Request(
            @NotNull Long disciplinaId,
            @NotNull TipoAtividade tipo,
            @NotBlank @Size(max = 150) String titulo,
            @Size(max = 1000) String descricao,
            @NotNull(message = "informe a data de realizacao ou o prazo de entrega") LocalDate dataEntrega,
            StatusAtividade status,
            @DecimalMin(value = "0", inclusive = false) @Digits(integer = 4, fraction = 2) BigDecimal peso,
            @Digits(integer = 4, fraction = 2) BigDecimal nota) {
    }

    /** RF15 */
    public record StatusRequest(@NotNull StatusAtividade status) {
    }

    /** RF16. nota = null apaga a nota lancada. */
    public record NotaRequest(@Digits(integer = 4, fraction = 2) BigDecimal nota) {
    }

    public record Response(Long id, Long disciplinaId, String disciplina, TipoAtividade tipo, String titulo,
                           String descricao, LocalDate dataEntrega, StatusAtividade status, Situacao situacao,
                           boolean atrasada, long diasParaEntrega, BigDecimal nota, BigDecimal peso,
                           LocalDateTime dataConclusao) {

        public static Response from(Atividade a, LocalDate hoje) {
            boolean atrasada = a.isAtrasada(hoje);
            Situacao situacao = a.getStatus() == StatusAtividade.CONCLUIDA ? Situacao.CONCLUIDA
                    : atrasada ? Situacao.ATRASADA : Situacao.PENDENTE;
            return new Response(a.getId(), a.getDisciplina().getId(), a.getDisciplina().getNome(), a.getTipo(),
                    a.getTitulo(), a.getDescricao(), a.getDataEntrega(), a.getStatus(), situacao, atrasada,
                    ChronoUnit.DAYS.between(hoje, a.getDataEntrega()), a.getNota(), a.getPeso(), a.getDataConclusao());
        }
    }
}
