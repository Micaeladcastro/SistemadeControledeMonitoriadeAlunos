package br.ucsal.monitoria.autenticacao.security;

import br.ucsal.monitoria.autenticacao.exception.ErroResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * O microservico so atende o API Gateway.
 * Toda requisicao para /api/** e /internal/** precisa do header X-Gateway-Key, que somente o
 * Gateway conhece e injeta. Chamadas diretas (Postman no 8081, outro servico...) recebem 403.
 */
@Component
public class GatewayOnlyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Gateway-Key";

    private final byte[] chave;
    private final ObjectMapper objectMapper;

    public GatewayOnlyFilter(@Value("${app.gateway-key:}") String chave, ObjectMapper objectMapper) {
        this.chave = chave.getBytes(StandardCharsets.UTF_8);
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return chave.length == 0 || !(uri.startsWith("/api/") || uri.startsWith("/internal/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String recebida = request.getHeader(HEADER);
        if (recebida == null || !MessageDigest.isEqual(chave, recebida.getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            objectMapper.writeValue(response.getWriter(),
                    ErroResponse.of(403, "Forbidden", "Acesso permitido somente atraves do API Gateway"));
            return;
        }
        chain.doFilter(request, response);
    }
}
