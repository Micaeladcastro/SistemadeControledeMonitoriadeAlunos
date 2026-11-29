package br.ucsal.monitoria.centroacademico.dto;

import br.ucsal.monitoria.centroacademico.model.HistoricoStatus;
import br.ucsal.monitoria.centroacademico.model.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class StatusDto {

    private StatusDto() {
    }

    public record MotivoRequest(@NotBlank(message = "informe o motivo") @Size(max = 500) String motivo) {
    }

    public record HistoricoResponse(Long id, String entidade, Long entidadeId, Status statusAnterior,
                                    Status statusNovo, String motivo, String usuarioLogin, LocalDateTime dataHora) {

        public static HistoricoResponse from(String entidade, HistoricoStatus h) {
            return new HistoricoResponse(h.getId(), entidade, h.getEntidadeId(), h.getStatusAnterior(),
                    h.getStatusNovo(), h.getMotivo(), h.getUsuarioLogin(), h.getDataHora());
        }
    }
}
