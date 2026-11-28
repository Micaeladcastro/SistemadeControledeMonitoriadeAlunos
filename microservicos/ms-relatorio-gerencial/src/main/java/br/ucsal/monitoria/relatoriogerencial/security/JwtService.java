package br.ucsal.monitoria.relatoriogerencial.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

/**
 * Valida o token JWT emitido pelo ms-auth no login.
 * Este servico NAO emite tokens: so confere a assinatura (mesmo JWT_SECRET) e le o login e os perfis.
 */
@Service
public class JwtService {

    private final SecretKey chave;

    public JwtService(@Value("${app.jwt.secret}") String segredo) {
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
    }

    /** Dados do usuario contidos no token. */
    public record UsuarioToken(String login, List<String> perfis) {
    }

    /** Retorna o usuario do token, ou vazio se o token for invalido ou estiver expirado. */
    public Optional<UsuarioToken> validar(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(chave).build().parseSignedClaims(token).getPayload();
            List<?> perfis = claims.get("perfis", List.class);
            List<String> lista = perfis == null ? List.of() : perfis.stream().map(String::valueOf).toList();
            return Optional.ofNullable(claims.getSubject()).map(login -> new UsuarioToken(login, lista));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
