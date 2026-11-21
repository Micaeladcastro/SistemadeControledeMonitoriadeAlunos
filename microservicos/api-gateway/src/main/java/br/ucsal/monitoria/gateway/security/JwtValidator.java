package br.ucsal.monitoria.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

/** Valida o JWT emitido pelo ms-autenticacao (mesmo segredo) e extrai os dados do usuario. */
@Component
public class JwtValidator {

    private final SecretKey chave;

    public JwtValidator(@Value("${app.jwt.secret}") String segredo) {
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
    }

    public Optional<UsuarioToken> validar(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(chave).build().parseSignedClaims(token).getPayload();
            if (c.getSubject() == null) {
                return Optional.empty();
            }
            List<?> perfis = c.get("perfis", List.class);
            return Optional.of(new UsuarioToken(
                    numero(c.get("uid")),
                    c.getSubject(),
                    c.get("nome", String.class),
                    perfis == null ? List.of() : perfis.stream().map(String::valueOf).toList(),
                    numero(c.get("docenteId")),
                    numero(c.get("discenteId"))));
        } catch (JwtException | IllegalArgumentException | ClassCastException e) {
            return Optional.empty();
        }
    }

    private static Long numero(Object valor) {
        return valor instanceof Number n ? n.longValue() : null;
    }
}
