package br.ucsal.monitoria.autenticacao.dto;

import br.ucsal.monitoria.autenticacao.model.Perfil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Contratos da API interna (/internal/**), chamada somente pelo orquestrador (API Gateway)
 * quando um docente ou discente e cadastrado, ativado ou inativado.
 */
public final class InternoDto {

    private InternoDto() {
    }

    /** Cria o login de um docente/discente (login = matricula) ou acumula o perfil num usuario existente. */
    public record CriarLoginRequest(@NotBlank @Size(max = 60) String login,
                                    @NotBlank @Size(max = 150) String nome,
                                    @Size(min = 6, message = "deve ter no minimo 6 caracteres") String senha,
                                    @NotNull Perfil perfil,
                                    Long docenteId,
                                    Long discenteId) {
    }

    /** Cadastro ativado/inativado: o login acompanha o cadastro (exceto se o usuario tiver outro perfil). */
    public record SincronizarAtivoRequest(@NotNull Perfil perfil, @NotNull Boolean ativo) {
    }
}
