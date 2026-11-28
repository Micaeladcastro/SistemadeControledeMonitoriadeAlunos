package br.ucsal.monitoria.discente.dto;

import br.ucsal.monitoria.discente.model.Discente;
import br.ucsal.monitoria.discente.model.Status;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Objetos de entrada (Request) e saida (Response) da API de Discentes (iguais aos do monolito). */
public final class DiscenteDto {

    private DiscenteDto() {
    }

    /**
     * Ao cadastrar, o orquestrador (API Gateway) cria o login no ms-autenticacao com login = matricula.
     * O campo senhaInicial e tratado pelo Gateway e nao chega a este servico.
     */
    public record Request(
            @NotBlank @Size(max = 30) String matricula,
            @NotBlank @Size(max = 150) String nome,
            @NotBlank @Email String email,
            @NotBlank @Size(max = 30) String telefone,
            @NotNull(message = "informe o curso") Long cursoId) {
    }

    public record Response(Long id, String matricula, String nome, String email, String telefone,
                           Long cursoId, String cursoSigla, String cursoDescricao, String login,
                           LocalDateTime dataCadastro, Status status) {

        /** @param curso dados atuais do curso (vindos do ms-curso) ou null para usar as copias do cadastro */
        public static Response from(Discente d, CursoResumoDto curso) {
            return new Response(d.getId(), d.getMatricula(), d.getNome(), d.getEmail(), d.getTelefone(),
                    d.getCursoId(), curso != null ? curso.sigla() : d.getCursoSigla(),
                    curso != null ? curso.descricao() : d.getCursoDescricao(), d.getLogin(),
                    d.getDataCadastro(), d.getStatus());
        }
    }
}
