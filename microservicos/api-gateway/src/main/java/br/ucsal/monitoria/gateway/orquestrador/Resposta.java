package br.ucsal.monitoria.gateway.orquestrador;

import org.springframework.http.HttpStatusCode;

/** Resposta de um microservico chamada pelo orquestrador (status + corpo JSON). */
record Resposta(HttpStatusCode status, String corpo) {

    boolean sucesso() {
        return status.is2xxSuccessful();
    }
}
