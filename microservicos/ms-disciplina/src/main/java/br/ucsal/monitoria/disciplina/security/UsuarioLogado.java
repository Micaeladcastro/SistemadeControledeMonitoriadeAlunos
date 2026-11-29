package br.ucsal.monitoria.disciplina.security;

import br.ucsal.monitoria.disciplina.exception.AcessoNegadoException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Atalhos para descobrir quem fez a requisicao (login e perfis vem do token JWT). */
public final class UsuarioLogado {

    private UsuarioLogado() {
    }

    /** Login do usuario atual, ou null se a requisicao for anonima. */
    public static String loginAtualOuNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof String login ? login : null;
    }

    public static String login() {
        String login = loginAtualOuNull();
        if (login == null) {
            throw new AcessoNegadoException("Usuario nao autenticado");
        }
        return login;
    }

    public static boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR"));
    }
}
