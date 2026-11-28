package br.ucsal.monitoria.gateway.orquestrador;

import br.ucsal.monitoria.gateway.exception.ErroResponse;
import br.ucsal.monitoria.gateway.security.AutenticacaoFilter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Chamadas do orquestrador aos microservicos, pelo NOME no Eureka (WebClient @LoadBalanced).
 * Repassa o usuario logado (Authorization e X-Usuario-*) e a X-Gateway-Key.
 */
@Component
public class ClienteServicos {

    private static final Logger log = LoggerFactory.getLogger(ClienteServicos.class);

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String gatewayKey;

    public ClienteServicos(WebClient.Builder loadBalancedBuilder, ObjectMapper objectMapper,
                           @Value("${app.gateway-key}") String gatewayKey) {
        this.webClient = loadBalancedBuilder.build();
        this.objectMapper = objectMapper;
        this.gatewayKey = gatewayKey;
    }

    /** Chama http://{servico}{caminho}. Nunca lanca erro: falhas de rede viram Resposta 503. */
    public Mono<Resposta> chamar(HttpMethod metodo, String servico, String caminho, String corpo, HttpHeaders origem) {
        var req = webClient.method(metodo)
                .uri("http://" + servico + caminho)
                .headers(h -> {
                    AutenticacaoFilter.HEADERS_USUARIO.forEach(nome -> {
                        String valor = origem.getFirst(nome);
                        if (valor != null) {
                            h.set(nome, valor);
                        }
                    });
                    h.set(AutenticacaoFilter.H_GATEWAY_KEY, gatewayKey);
                    h.setAccept(List.of(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PDF, MediaType.ALL));
                });
        var comCorpo = corpo == null || corpo.isBlank() ? req
                : req.contentType(MediaType.APPLICATION_JSON).bodyValue(corpo);
        return comCorpo
                .exchangeToMono(r -> r.bodyToMono(byte[].class).defaultIfEmpty(new byte[0])
                        .map(b -> new Resposta(r.statusCode(), b, r.headers().contentType().orElse(null))))
                .onErrorResume(e -> {
                    log.warn("{} indisponivel: {}", servico, e.getMessage());
                    return Mono.just(erro(HttpStatus.SERVICE_UNAVAILABLE, "Servico indisponivel no momento: " + servico));
                });
    }

    public Mono<Resposta> get(String servico, String caminho, HttpHeaders origem) {
        return chamar(HttpMethod.GET, servico, caminho, null, origem);
    }

    public ObjectNode lerObjeto(String json) {
        try {
            JsonNode node = objectMapper.readTree(json == null || json.isBlank() ? "{}" : json);
            return node instanceof ObjectNode o ? o : null;
        } catch (Exception e) {
            return null;
        }
    }

    public JsonNode lerJson(String json) {
        try {
            return objectMapper.readTree(json == null || json.isBlank() ? "null" : json);
        } catch (Exception e) {
            return null;
        }
    }

    public ObjectNode novoObjeto() {
        return objectMapper.createObjectNode();
    }

    public Resposta erro(HttpStatus status, String mensagem) {
        try {
            return new Resposta(status, objectMapper.writeValueAsString(
                    ErroResponse.of(status.value(), status.getReasonPhrase(), mensagem)));
        } catch (Exception e) {
            return new Resposta(status, objectMapper.valueToTree(Map.of("mensagem", mensagem)).toString());
        }
    }
}
