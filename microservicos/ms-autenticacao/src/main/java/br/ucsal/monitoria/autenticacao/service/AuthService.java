package br.ucsal.monitoria.autenticacao.service;

import br.ucsal.monitoria.autenticacao.dto.AuthDto;
import br.ucsal.monitoria.autenticacao.model.Usuario;
import br.ucsal.monitoria.autenticacao.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    /** Valida login/senha contra o banco (BCrypt) e devolve o token JWT. */
    public AuthDto.LoginResponse login(AuthDto.LoginRequest req) {
        var auth = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(req.login(), req.senha()));
        Usuario usuario = (Usuario) auth.getPrincipal();
        Instant expiraEm = jwtService.novaExpiracao();
        return new AuthDto.LoginResponse(jwtService.gerarToken(usuario, expiraEm), "Bearer", expiraEm,
                AuthDto.UsuarioAtual.from(usuario));
    }
}
