package br.ucsal.monitoria.autenticacao.security;

import br.ucsal.monitoria.autenticacao.exception.AcessoNegadoException;
import br.ucsal.monitoria.autenticacao.model.Usuario;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Atalho para descobrir quem esta fazendo a requisicao. */
@Component
public class UsuarioLogado {

    public Usuario usuario() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Usuario usuario)) {
            throw new AcessoNegadoException("Usuario nao autenticado");
        }
        return usuario;
    }
}
