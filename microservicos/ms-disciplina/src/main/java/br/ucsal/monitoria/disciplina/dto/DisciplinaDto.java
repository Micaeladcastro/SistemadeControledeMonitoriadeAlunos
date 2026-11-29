package br.ucsal.monitoria.disciplina.dto;

import br.ucsal.monitoria.disciplina.model.Disciplina;
import br.ucsal.monitoria.disciplina.model.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Objetos de entrada (Request) e saida (Response) da API de Disciplinas (iguais aos do monolito). */
public final class DisciplinaDto {

    private DisciplinaDto() {
    }

    /** O docente e preenchido automaticamente com o usuario logado. */
    public record Request(
            @NotBlank @Size(max = 20) String sigla,
            @NotBlank @Size(max = 200) String descricao,
            @NotNull(message = "informe o curso") Long cursoId,
            @NotNull @Positive Integer cargaHoraria) {
    }

    public record Response(Long id, String sigla, String descricao, Long cursoId, String cursoSigla,
                           Integer cargaHoraria, Long docenteId, String docenteNome,
                           LocalDateTime dataCadastro, Status status) {

        /** @param cursoSigla sigla atual do curso (vinda do ms-curso) ou null para usar a copia do cadastro */
        public static Response from(Disciplina d, String cursoSigla) {
            return new Response(d.getId(), d.getSigla(), d.getDescricao(), d.getCursoId(),
                    cursoSigla != null ? cursoSigla : d.getCursoSigla(), d.getCargaHoraria(),
                    d.getDocenteId(), d.getDocenteNome(), d.getDataCadastro(), d.getStatus());
        }
    }
}
