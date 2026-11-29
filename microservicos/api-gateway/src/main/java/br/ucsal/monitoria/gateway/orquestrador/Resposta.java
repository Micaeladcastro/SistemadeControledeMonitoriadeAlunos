package br.ucsal.monitoria.gateway.orquestrador;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;

/** Resposta de um microservico chamado pelo orquestrador (status, corpo e tipo do conteudo). */
public record Resposta(HttpStatusCode status, byte[] bytes, MediaType tipo) {

    public Resposta(HttpStatusCode status, String json) {
        this(status, json == null ? new byte[0] : json.getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_JSON);
    }

    public boolean sucesso() {
        return status.is2xxSuccessful();
    }

    public String corpo() {
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
