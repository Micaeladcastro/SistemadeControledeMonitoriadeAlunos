package br.ucsal.monitoria.gateway.orquestrador;

import br.ucsal.monitoria.gateway.security.AutenticacaoFilter;
import br.ucsal.monitoria.gateway.security.UsuarioToken;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.util.function.BiFunction;

import static org.springframework.web.reactive.function.server.RequestPredicates.*;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

/**
 * Rotas atendidas pelo ORQUESTRADOR (tem prioridade sobre as rotas simples do Gateway).
 * Os caminhos sao os mesmos do monolito, entao o front-end nao precisa mudar nada.
 * Qualquer outra requisicao segue pelo roteamento normal (application.yml).
 */
@Configuration
public class OrquestradorRoutes {

    @Bean
    public RouterFunction<ServerResponse> rotasOrquestradas(OrquestradorService cadastros,
                                                            OrquestradorMonitoriaService monitorias) {
        return route()
                // ---- Docente/Discente: cadastro + login no ms-autenticacao (com compensacao)
                .POST("/api/docentes", req -> cadastrar(cadastros, TipoCadastro.DOCENTE, req))
                .PATCH("/api/docentes/{id}/inativar", req -> status(cadastros, TipoCadastro.DOCENTE, req, false))
                .PATCH("/api/docentes/{id}/ativar", req -> status(cadastros, TipoCadastro.DOCENTE, req, true))
                .POST("/api/discentes", req -> cadastrar(cadastros, TipoCadastro.DISCENTE, req))
                .PATCH("/api/discentes/{id}/inativar", req -> status(cadastros, TipoCadastro.DISCENTE, req, false))
                .PATCH("/api/discentes/{id}/ativar", req -> status(cadastros, TipoCadastro.DISCENTE, req, true))
                // ---- Monitoria: regras com ms-disciplina e ms-discente; cada um ve as suas
                .GET("/api/monitorias", req -> semCorpo(req, (u, h) ->
                        monitorias.listarMonitorias(u, req.uri().getRawQuery(), h)))
                .GET("/api/monitorias/{id}", req -> semCorpo(req, (u, h) ->
                        monitorias.buscarMonitoria(u, req.pathVariable("id"), h)))
                .GET("/api/monitorias/{id}/historico", req -> semCorpo(req, (u, h) ->
                        monitorias.historicoMonitoria(u, req.pathVariable("id"), h)))
                .POST("/api/monitorias", req -> comCorpo(req, (u, h, c) -> monitorias.criarMonitoria(u, c, h)))
                .PUT("/api/monitorias/{id}", req -> comCorpo(req, (u, h, c) ->
                        monitorias.alterarMonitoria(u, req.pathVariable("id"), c, h)))
                .PATCH("/api/monitorias/{id}/{acao}", req -> comCorpo(req, (u, h, c) ->
                        monitorias.alterarStatusMonitoria(u, req.pathVariable("id"), req.pathVariable("acao"), c, h)))
                // ---- Relatorio da monitoria: somente o discente da monitoria escreve
                .GET("/api/relatorios-monitoria", req -> semCorpo(req, monitorias::listarRelatorios))
                .GET("/api/relatorios-monitoria/{id}", req -> semCorpo(req, (u, h) ->
                        monitorias.buscarRelatorio(u, "/" + req.pathVariable("id"), h)))
                .GET("/api/relatorios-monitoria/por-monitoria/{id}", req -> semCorpo(req, (u, h) ->
                        monitorias.buscarRelatorio(u, "/por-monitoria/" + req.pathVariable("id"), h)))
                .GET("/api/relatorios/monitorias/{id}/final", req -> semCorpo(req, (u, h) ->
                        monitorias.pdfFinal(u, req.pathVariable("id"), h)))
                .POST("/api/relatorios-monitoria", req -> comCorpo(req, (u, h, c) -> monitorias.criarRelatorio(u, c, h)))
                .PUT("/api/relatorios-monitoria/{id}", req -> comCorpo(req, (u, h, c) ->
                        monitorias.alterarRelatorio(u, HttpMethod.PUT, req.pathVariable("id"), "", c, h)))
                .PATCH("/api/relatorios-monitoria/{id}/{acao}", req -> comCorpo(req, (u, h, c) ->
                        monitorias.alterarRelatorio(u, HttpMethod.PATCH, req.pathVariable("id"),
                                "/" + req.pathVariable("acao"), c, h)))
                .build();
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

    interface ComCorpo {
        Mono<Resposta> aplicar(UsuarioToken u, HttpHeaders h, String corpo);
    }

    private static Mono<ServerResponse> semCorpo(ServerRequest req, BiFunction<UsuarioToken, HttpHeaders, Mono<Resposta>> f) {
        return f.apply(usuario(req), req.headers().asHttpHeaders()).flatMap(OrquestradorRoutes::responder);
    }

    private static Mono<ServerResponse> comCorpo(ServerRequest req, ComCorpo f) {
        return req.bodyToMono(String.class).defaultIfEmpty("")
                .flatMap(c -> f.aplicar(usuario(req), req.headers().asHttpHeaders(), c))
                .flatMap(OrquestradorRoutes::responder);
    }

    /** Usuario do token, colocado na requisicao pelo AutenticacaoFilter. */
    private static UsuarioToken usuario(ServerRequest req) {
        return req.exchange().getAttribute(AutenticacaoFilter.ATRIBUTO_USUARIO);
    }

    private static Mono<ServerResponse> responder(Resposta r) {
        var builder = ServerResponse.status(r.status());
        if (r.bytes().length == 0) {
            return builder.build();
        }
        if (r.tipo() != null) {
            builder.contentType(r.tipo());
        }
        return builder.bodyValue(r.bytes());
    }
}
