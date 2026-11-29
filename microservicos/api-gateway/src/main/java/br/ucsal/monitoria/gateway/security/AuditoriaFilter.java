package br.ucsal.monitoria.gateway.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AUDITORIA (requisito 4 do monolito): registra TODA requisicao a /api/** no ms-auditoria
 * (quem, metodo + caminho, qual microservico atendeu, status HTTP e IP), inclusive acessos negados.
 * O envio e assincrono: se o ms-auditoria estiver fora do ar, a requisicao do usuario nao e afetada.
 */
@Component
public class AuditoriaFilter implements WebFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaFilter.class);

    private final WebClient webClient;
    private final String msAuditoria;
    private final String gatewayKey;

    public AuditoriaFilter(WebClient.Builder loadBalancedBuilder,
                           @Value("${app.servicos.auditoria}") String msAuditoria,
                           @Value("${app.gateway-key}") String gatewayKey) {
        this.webClient = loadBalancedBuilder.build();
        this.msAuditoria = msAuditoria;
        this.gatewayKey = gatewayKey;
    }

    @Override
    public int getOrder() {
        return -200; // envolve a autenticacao, para registrar tambem os 401/403
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String caminho = request.getPath().pathWithinApplication().value();
        if (!caminho.startsWith("/api/") || "OPTIONS".equals(request.getMethod().name())) {
            return chain.filter(exchange);
        }
        return chain.filter(exchange).doFinally(sinal -> registrar(exchange));
    }

    private void registrar(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        UsuarioToken usuario = exchange.getAttribute(AutenticacaoFilter.ATRIBUTO_USUARIO);
        Route rota = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        String query = request.getURI().getRawQuery();

        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("usuarioLogin", usuario != null ? usuario.login() : null);
        registro.put("metodo", request.getMethod().name());
        registro.put("uri", request.getPath().value() + (query == null ? "" : "?" + query));
        registro.put("acao", rota != null ? rota.getId() : "orquestrador");
        registro.put("statusHttp", exchange.getResponse().getStatusCode() == null ? 200
                : exchange.getResponse().getStatusCode().value());
        registro.put("ip", request.getRemoteAddress() == null ? null
                : request.getRemoteAddress().getAddress().getHostAddress());

        webClient.post().uri("http://" + msAuditoria + "/internal/logs")
                .header(AutenticacaoFilter.H_GATEWAY_KEY, gatewayKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(registro)
                .retrieve().toBodilessEntity()
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(ok -> { }, e -> log.debug("Auditoria nao registrada: {}", e.getMessage()));
    }
}
