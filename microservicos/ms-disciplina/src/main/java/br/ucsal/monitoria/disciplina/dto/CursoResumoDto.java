package br.ucsal.monitoria.disciplina.dto;

import br.ucsal.monitoria.disciplina.model.Status;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Parte da resposta do ms-curso (GET /api/cursos/{id}) que interessa a este servico. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CursoResumoDto(Long id, String sigla, String descricao, Status status) {
}
