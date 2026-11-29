package br.ucsal.monitoria.gateway.security;

import br.ucsal.monitoria.gateway.exception.RespostaErro;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/**
 * Seguranca na entrada do sistema, aplicada a todo /api/** (rotas e orquestrador):
 * 1. confere a X-Frontend-Key (so o front-end acessa o back, regra da 1a unidade);
 * 2. valida o JWT (exceto no login);
 * 3. aplica as regras de acesso por perfil (RegrasAcesso);
 * 4. repassa o usuario aos microservicos em headers X-Usuario-*, X-Docente-Id e X-Discente-Id.
 * Headers internos enviados pelo cliente sao removidos, para ninguem se passar por outro usuario.
 */
@Component
public class AutenticacaoFilter implements WebFilter, Ordered {

    public static final String ATRIBUTO_USUARIO = "monitoria.usuario";

    public static final String H_FRONTEND_KEY = "X-Frontend-Key";
    public static final String H_GATEWAY_KEY = "X-Gateway-Key";
    public static final String H_USUARIO_ID = "X-Usuario-Id";
    public static final String H_USUARIO_LOGIN = "X-Usuario-Login";
    public static final String H_USUARIO_NOME = "X-Usuario-Nome";
    public static final String H_USUARIO_PERFIS = "X-Usuario-Perfis";
    public static final String H_DOCENTE_ID = "X-Docente-Id";
    public static final String H_DISCENTE_ID = "X-Discente-Id";

    /** Headers repassados aos microservicos (o orquestrador tambem os usa). */
    public static final List<String> HEADERS_USUARIO = List.of(HttpHeaders.AUTHORIZATION, H_USUARIO_ID,
            H_USUARIO_LOGIN, H_USUARIO_NOME, H_USUARIO_PERFIS, H_DOCENTE_ID, H_DISCENTE_ID);

    private static final List<String> HEADERS_INTERNOS = List.of(H_GATEWAY_KEY, H_FRONTEND_KEY, H_USUARIO_ID,
            H_USUARIO_LOGIN, H_USUARIO_NOME, H_USUARIO_PERFIS, H_DOCENTE_ID, H_DISCENTE_ID);

    private final JwtValidator jwtValidator;
    private final RegrasAcesso regrasAcesso;
    private final ObjectMapper objectMapper;
    private final byte[] frontendKey;

    public AutenticacaoFilter(JwtValidator jwtValidator, RegrasAcesso regrasAcesso, ObjectMapper objectMapper,
                              @Value("${app.frontend-key:}") String frontendKey) {
        this.jwtValidator = jwtValidator;
        this.regrasAcesso = regrasAcesso;
        this.objectMapper = objectMapper;
        this.frontendKey = frontendKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public int getOrder() {
        return -100; // depois do CORS, antes do roteamento
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String caminho = request.getPath().pathWithinApplication().value();
        HttpMethod metodo = request.getMethod();

        if (!caminho.startsWith("/api/") || HttpMethod.OPTIONS.equals(metodo)) {
            return chain.filter(exchange);
        }

        if (frontendKey.length > 0 && !chaveValida(request.getHeaders().getFirst(H_FRONTEND_KEY))) {
            return erro(exchange, HttpStatus.FORBIDDEN, "Acesso permitido somente atraves do front-end");
        }

        var regra = regrasAcesso.encontrar(metodo, caminho).orElse(null);
        if (regra != null && regra.publica()) {
            return chain.filter(exchange.mutate().request(limpar(request).build()).build());
        }

        String auth = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        UsuarioToken usuario = auth != null && auth.startsWith("Bearer ")
                ? jwtValidator.validar(auth.substring(7)).orElse(null) : null;
        if (usuario == null) {
            return erro(exchange, HttpStatus.UNAUTHORIZED, "Faca login para acessar este recurso");
        }
        if (regra != null && !usuario.temAlgum(regra.perfis())) {
            return erro(exchange, HttpStatus.FORBIDDEN, "Seu perfil nao tem permissao para esta operacao");
        }

        ServerHttpRequest.Builder builder = limpar(request);
        builder.headers(h -> {
            definir(h, H_USUARIO_ID, usuario.id());
            h.set(H_USUARIO_LOGIN, usuario.login());
            h.set(H_USUARIO_NOME, URLEncoder.encode(usuario.nome() == null ? "" : usuario.nome(), StandardCharsets.UTF_8));
            h.set(H_USUARIO_PERFIS, String.join(",", usuario.perfis()));
            definir(h, H_DOCENTE_ID, usuario.docenteId());
            definir(h, H_DISCENTE_ID, usuario.discenteId());
        });
        ServerWebExchange mutado = exchange.mutate().request(builder.build()).build();
        mutado.getAttributes().put(ATRIBUTO_USUARIO, usuario);
        return chain.filter(mutado);
    }

    private ServerHttpRequest.Builder limpar(ServerHttpRequest request) {
        return request.mutate().headers(h -> HEADERS_INTERNOS.forEach(h::remove));
    }

    private boolean chaveValida(String recebida) {
        return recebida != null && MessageDigest.isEqual(frontendKey, recebida.getBytes(StandardCharsets.UTF_8));
    }

    private static void definir(HttpHeaders h, String nome, Long valor) {
        if (valor != null) {
            h.set(nome, valor.toString());
        }
    }

    private Mono<Void> erro(ServerWebExchange exchange, HttpStatus status, String mensagem) {
        return RespostaErro.escrever(exchange.getResponse(), objectMapper, status, mensagem);
    }
}
