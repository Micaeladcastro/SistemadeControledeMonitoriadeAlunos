package br.ucsal.monitoria.centroacademico.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class UsuarioLogado {

    private UsuarioLogado() {
    }

    public static String loginAtualOuNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof String login ? login : null;
    }
}
