package br.ucsal.monitoria.auditoria.security;

import br.ucsal.monitoria.auditoria.exception.ErroResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** A API interna (/internal/**) so aceita chamadas do API Gateway (header X-Gateway-Key). */
public class GatewayKeyFilter extends OncePerRequestFilter {

    private final byte[] chave;
    private final ObjectMapper objectMapper;

    public GatewayKeyFilter(String chave, ObjectMapper objectMapper) {
        this.chave = chave.getBytes(StandardCharsets.UTF_8);
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return chave.length == 0 || !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String recebida = request.getHeader("X-Gateway-Key");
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
