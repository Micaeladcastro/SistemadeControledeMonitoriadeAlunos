package br.ucsal.monitoria.agenda.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** RF01: cadastro do estudante com e-mail e senha. */
public record CadastroEstudanteDto(
        @NotBlank @Size(max = 150) String nome,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 6, max = 72, message = "deve ter entre 6 e 72 caracteres") String senha) {
}
