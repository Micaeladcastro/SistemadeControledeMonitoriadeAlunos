package br.ucsal.monitoria.disciplina.dto;

import br.ucsal.monitoria.disciplina.model.Status;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Parte da resposta do ms-docente (GET /api/docentes/me) que interessa a este servico. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DocenteResumoDto(Long id, String matricula, String nome, Status status) {
}
