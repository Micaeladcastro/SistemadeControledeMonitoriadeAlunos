package br.ucsal.monitoria.gateway.security;

import java.util.List;

/** Dados do usuario extraidos do JWT. */
public record UsuarioToken(Long id, String login, String nome, List<String> perfis, Long docenteId, Long discenteId) {

    public boolean temAlgum(List<String> exigidos) {
        return exigidos.isEmpty() || perfis.stream().anyMatch(exigidos::contains);
    }
}
