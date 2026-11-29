package br.ucsal.monitoria.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import reactor.core.publisher.Mono;

/** Escreve um ErroResponse em JSON direto na resposta reativa. */
public final class RespostaErro {

    private RespostaErro() {
    }

    public static Mono<Void> escrever(ServerHttpResponse response, ObjectMapper om, HttpStatus status, String mensagem) {
        if (response.isCommitted()) {
            return Mono.empty();
        }
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] corpo;
        try {
            corpo = om.writeValueAsBytes(ErroResponse.of(status.value(), status.getReasonPhrase(), mensagem));
        } catch (JsonProcessingException e) {
            corpo = new byte[0];
        }
        DataBuffer buffer = response.bufferFactory().wrap(corpo);
        return response.writeWith(Mono.just(buffer));
    }
}
