package br.ucsal.monitoria.gateway.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/** Mesmo formato de erro do monolito e dos microservicos: {status, erro, mensagem}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroResponse(LocalDateTime timestamp, int status, String erro, String mensagem) {

    public static ErroResponse of(int status, String erro, String mensagem) {
        return new ErroResponse(LocalDateTime.now(), status, erro, mensagem);
    }
}
