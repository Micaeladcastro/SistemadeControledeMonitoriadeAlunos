package br.ucsal.monitoria.centroacademico.dto;
import br.ucsal.monitoria.centroacademico.model.CentroAcademico;
import br.ucsal.monitoria.centroacademico.model.Status;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class CentroAcademicoDto {

    private CentroAcademicoDto() {
    }

    public record Request(
            @NotBlank @Size(max = 20) String sigla,
            @NotBlank @Size(max = 200) String nome,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 30) String telefone,
            @NotBlank(message = "informe o coordenador") @Size(max = 150) String coordenador,
            @NotNull(message = "informe a IES") Long iesId) {
    }

    public record Response(Long id, String sigla, String nome, String email, String telefone, String coordenador,
                           Long iesId, String iesSigla, LocalDateTime dataCadastro, Status status) {

        public static Response from(CentroAcademico c, String iesSigla) {
            return new Response(c.getId(), c.getSigla(), c.getNome(), c.getEmail(), c.getTelefone(), c.getCoordenador(),
                    c.getIesId(), iesSigla != null ? iesSigla : c.getIesSigla(), c.getDataCadastro(), c.getStatus());
        }
    }
}
