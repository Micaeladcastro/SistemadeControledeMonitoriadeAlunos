package br.ucsal.monitoria.autenticacao.controller;

import br.ucsal.monitoria.autenticacao.dto.AuthDto;
import br.ucsal.monitoria.autenticacao.security.UsuarioLogado;
import br.ucsal.monitoria.autenticacao.service.AuthService;
import br.ucsal.monitoria.autenticacao.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UsuarioService usuarioService;
    private final UsuarioLogado usuarioLogado;

    /** Publico. Devolve o token JWT que o front deve enviar em "Authorization: Bearer ...". */
    @PostMapping("/login")
    public AuthDto.LoginResponse login(@Valid @RequestBody AuthDto.LoginRequest req) {
        return authService.login(req);
    }

    /** Dados do usuario logado (perfis, docenteId, discenteId) para o front montar o menu. */
    @GetMapping("/me")
    public AuthDto.UsuarioAtual me() {
        return AuthDto.UsuarioAtual.from(usuarioLogado.usuario());
    }

    @PutMapping("/senha")
    public ResponseEntity<Void> trocarSenha(@Valid @RequestBody AuthDto.TrocarSenhaRequest req) {
        usuarioService.trocarSenha(req.senhaAtual(), req.novaSenha());
        return ResponseEntity.noContent().build();
    }
}
