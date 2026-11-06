package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.agenda.dto.CadastroEstudanteDto;
import br.ucsal.monitoria.dto.AuthDto;
import br.ucsal.monitoria.entity.Perfil;
import br.ucsal.monitoria.entity.Usuario;
import br.ucsal.monitoria.exception.RegraNegocioException;
import br.ucsal.monitoria.repository.UsuarioRepository;
import br.ucsal.monitoria.security.JwtService;
import br.ucsal.monitoria.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

/** RF01: auto cadastro do estudante. O e-mail vira o login; a senha e gravada com BCrypt (RNF05). */
@Service
@RequiredArgsConstructor
public class EstudanteService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthService authService;

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Cria a conta e ja devolve o token, para o estudante entrar direto. */
    @Transactional
    public AuthDto.LoginResponse cadastrar(CadastroEstudanteDto req) {
        String email = normalizarEmail(req.email());
        if (usuarioRepository.existsByLogin(email)) {
            throw new RegraNegocioException("Ja existe uma conta cadastrada com este e-mail");
        }
        Usuario usuario = usuarioRepository.save(new Usuario(email, passwordEncoder.encode(req.senha()),
                req.nome().trim(), Set.of(Perfil.ESTUDANTE)));
        return new AuthDto.LoginResponse(jwtService.gerarToken(usuario), "Bearer", jwtService.expiracao(),
                authService.atual(usuario));
    }
}
