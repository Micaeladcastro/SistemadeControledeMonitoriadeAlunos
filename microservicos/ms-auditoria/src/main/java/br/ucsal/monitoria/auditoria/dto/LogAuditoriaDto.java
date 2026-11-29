package br.ucsal.monitoria.auditoria.dto;

import br.ucsal.monitoria.auditoria.model.LogAuditoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Entrada (enviada pelo API Gateway) e saida (consulta do administrador) da auditoria. */
public final class LogAuditoriaDto {

    private LogAuditoriaDto() {
    }

    public record Request(@Size(max = 60) String usuarioLogin,
                          @NotBlank @Size(max = 10) String metodo,
                          @NotBlank String uri,
                          @Size(max = 200) String acao,
                          @NotNull Integer statusHttp,
                          @Size(max = 60) String ip) {
    }

    /** Mesmo formato do monolito: id, usuarioLogin, metodo, uri, acao, statusHttp, ip, dataHora. */
    public record Response(Long id, String usuarioLogin, String metodo, String uri, String acao,
                           Integer statusHttp, String ip, LocalDateTime dataHora) {

        public static Response from(LogAuditoria l) {
            return new Response(l.getId(), l.getUsuarioLogin(), l.getMetodo(), l.getUri(), l.getAcao(),
                    l.getStatusHttp(), l.getIp(), l.getDataHora());
        }
    }
}
