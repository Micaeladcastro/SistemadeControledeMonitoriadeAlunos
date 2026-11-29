package br.ucsal.monitoria.curso.dto;

import br.ucsal.monitoria.curso.model.Curso;
import br.ucsal.monitoria.curso.model.Status;
import br.ucsal.monitoria.curso.model.Turno;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.TreeSet;

/** Objetos de entrada (Request) e saida (Response) da API de Cursos (iguais aos do monolito). */
public final class CursoDto {

    private CursoDto() {
    }

    public record Request(
            @NotBlank @Size(max = 20) String sigla,
            @NotBlank @Size(max = 200) String descricao,
            @NotNull(message = "informe o centro academico") Long centroAcademicoId,
            @NotEmpty(message = "informe ao menos um turno") Set<Turno> turnos,
            @NotBlank(message = "informe o coordenador") @Size(max = 150) String coordenador) {
    }

    public record Response(Long id, String sigla, String descricao, Long centroAcademicoId, String centroAcademicoSigla,
                           String iesSigla, Set<Turno> turnos, String coordenador, LocalDateTime dataCadastro,
                           Status status) {

        /** @param ca dados atuais do CA (vindos do ms-centro-academico) ou null para usar as copias do cadastro */
        public static Response from(Curso c, CentroAcademicoResumoDto ca) {
            return new Response(c.getId(), c.getSigla(), c.getDescricao(), c.getCentroAcademicoId(),
                    ca != null ? ca.sigla() : c.getCentroAcademicoSigla(),
                    ca != null ? ca.iesSigla() : c.getIesSigla(),
                    new TreeSet<>(c.getTurnos()), c.getCoordenador(), c.getDataCadastro(), c.getStatus());
        }
    }
}
