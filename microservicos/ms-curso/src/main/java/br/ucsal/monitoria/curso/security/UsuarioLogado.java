package br.ucsal.monitoria.curso.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Atalho para descobrir quem fez a requisicao (usado no historico de status). */
public final class UsuarioLogado {

    private UsuarioLogado() {
    }

    /** Login do usuario atual, ou null se a requisicao for anonima. */
    public static String loginAtualOuNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof String login ? login : null;
    }
}
