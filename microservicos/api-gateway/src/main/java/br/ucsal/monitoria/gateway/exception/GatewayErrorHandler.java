package br.ucsal.monitoria.gateway.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;

/**
 * Padroniza os erros do proprio Gateway no formato {status, erro, mensagem}.
 * Principal caso: microservico fora do ar / nao registrado no Eureka -> 503.
 */
@Component
@Order(-2) // antes do handler padrao do Spring Boot
public class GatewayErrorHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper;

    public GatewayErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        String mensagem = "Erro interno no API Gateway";

        if (ex instanceof ResponseStatusException rse) {
            status = HttpStatus.resolve(rse.getStatusCode().value());
            if (status == null) {
                status = HttpStatus.INTERNAL_SERVER_ERROR;
            }
            mensagem = switch (status) {
                case SERVICE_UNAVAILABLE -> "Servico indisponivel no momento. Verifique se o microservico esta "
                        + "rodando e registrado no Eureka";
                case NOT_FOUND -> "Recurso nao encontrado";
                case GATEWAY_TIMEOUT -> "O microservico demorou demais para responder";
                default -> rse.getReason() != null ? rse.getReason() : status.getReasonPhrase();
            };
        } else if (ex instanceof ConnectException || ex.getCause() instanceof ConnectException) {
            status = HttpStatus.SERVICE_UNAVAILABLE;
            mensagem = "Nao foi possivel conectar ao microservico";
        } else {
            log.error("Erro nao tratado no Gateway em {}", exchange.getRequest().getPath(), ex);
        }
        return RespostaErro.escrever(exchange.getResponse(), objectMapper, status, mensagem);
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GatewayErrorHandler.class);
}
