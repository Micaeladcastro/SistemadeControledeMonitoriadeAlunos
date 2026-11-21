package br.ucsal.monitoria.gateway.orquestrador;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import static org.springframework.web.reactive.function.server.RequestPredicates.PATCH;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

/**
 * Rotas atendidas pelo ORQUESTRADOR (tem prioridade sobre as rotas simples do Gateway).
 * Os caminhos sao os mesmos do monolito, entao o front-end nao precisa mudar nada.
 * Qualquer outra requisicao (ex.: GET /api/docentes) segue pelo roteamento normal (application.yml).
 */
@Configuration
public class OrquestradorRoutes {

    @Bean
    public RouterFunction<ServerResponse> rotasOrquestradas(OrquestradorService orquestrador) {
        return route(POST("/api/docentes"), req -> cadastrar(orquestrador, TipoCadastro.DOCENTE, req))
                .andRoute(PATCH("/api/docentes/{id}/inativar"), req -> status(orquestrador, TipoCadastro.DOCENTE, req, false))
                .andRoute(PATCH("/api/docentes/{id}/ativar"), req -> status(orquestrador, TipoCadastro.DOCENTE, req, true))
                .andRoute(POST("/api/discentes"), req -> cadastrar(orquestrador, TipoCadastro.DISCENTE, req))
                .andRoute(PATCH("/api/discentes/{id}/inativar"), req -> status(orquestrador, TipoCadastro.DISCENTE, req, false))
                .andRoute(PATCH("/api/discentes/{id}/ativar"), req -> status(orquestrador, TipoCadastro.DISCENTE, req, true));
    }

    private static Mono<ServerResponse> cadastrar(OrquestradorService o, TipoCadastro tipo, ServerRequest req) {
        return req.bodyToMono(String.class).defaultIfEmpty("")
                .flatMap(corpo -> o.cadastrar(tipo, corpo, req.headers().asHttpHeaders()))
                .flatMap(OrquestradorRoutes::responder);
    }

    private static Mono<ServerResponse> status(OrquestradorService o, TipoCadastro tipo, ServerRequest req, boolean ativar) {
        return req.bodyToMono(String.class).defaultIfEmpty("")
                .flatMap(corpo -> o.alterarStatus(tipo, req.pathVariable("id"), ativar, corpo, req.headers().asHttpHeaders()))
                .flatMap(OrquestradorRoutes::responder);
    }

    private static Mono<ServerResponse> responder(Resposta r) {
        var builder = ServerResponse.status(r.status());
        return r.corpo().isEmpty() ? builder.build()
                : builder.contentType(MediaType.APPLICATION_JSON).bodyValue(r.corpo());
    }
}
