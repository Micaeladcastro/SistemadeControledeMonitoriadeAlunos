package br.ucsal.monitoria.docente.dto;

import br.ucsal.monitoria.docente.model.Docente;
import br.ucsal.monitoria.docente.model.Status;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Objetos de entrada (Request) e saida (Response) da API de Docentes (iguais aos do monolito). */
public final class DocenteDto {

    private DocenteDto() {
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
            @NotNull(message = "informe o centro academico") Long centroAcademicoId) {
    }

    public record Response(Long id, String matricula, String nome, String email, String telefone,
                           Long centroAcademicoId, String centroAcademicoSigla, String login,
                           LocalDateTime dataCadastro, Status status) {

        /** @param caSigla sigla atual do CA (vinda do ms-centro-academico) ou null para usar a copia do cadastro */
        public static Response from(Docente d, String caSigla) {
            return new Response(d.getId(), d.getMatricula(), d.getNome(), d.getEmail(), d.getTelefone(),
                    d.getCentroAcademicoId(), caSigla != null ? caSigla : d.getCentroAcademicoSigla(), d.getLogin(),
                    d.getDataCadastro(), d.getStatus());
        }
    }
}
