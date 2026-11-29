package br.ucsal.monitoria.autenticacao.security;

import br.ucsal.monitoria.autenticacao.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

/**
 * Gera e valida os tokens JWT.
 * O token leva login, nome, perfis, docenteId e discenteId: o API Gateway valida o token
 * com o mesmo segredo e repassa esses dados aos outros microservicos em headers (X-Usuario-*).
 */
@Service
public class JwtService {

    private final SecretKey chave;
    private final long expiracaoMinutos;

    public JwtService(@Value("${app.jwt.secret}") String segredo,
                      @Value("${app.jwt.expiration-minutes}") long expiracaoMinutos) {
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        this.expiracaoMinutos = expiracaoMinutos;
    }

    public String gerarToken(Usuario usuario, Instant expiraEm) {
        var builder = Jwts.builder()
                .subject(usuario.getLogin())
                .claim("uid", usuario.getId())
                .claim("nome", usuario.getNome())
                .claim("perfis", usuario.getPerfis().stream().map(Enum::name).sorted().toList());
        if (usuario.getDocenteId() != null) {
            builder.claim("docenteId", usuario.getDocenteId());
        }
        if (usuario.getDiscenteId() != null) {
            builder.claim("discenteId", usuario.getDiscenteId());
        }
        return builder
                .issuedAt(new Date())
                .expiration(Date.from(expiraEm))
                .signWith(chave)
                .compact();
    }

    public Instant novaExpiracao() {
        return Instant.now().plus(expiracaoMinutos, ChronoUnit.MINUTES);
    }

    /** Retorna o login contido no token, ou vazio se o token for invalido/expirado. */
    public Optional<String> extrairLogin(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(chave).build().parseSignedClaims(token).getPayload();
            return Optional.ofNullable(claims.getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
