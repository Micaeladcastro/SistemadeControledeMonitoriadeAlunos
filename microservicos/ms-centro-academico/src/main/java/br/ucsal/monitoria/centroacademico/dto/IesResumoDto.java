package br.ucsal.monitoria.centroacademico.dto;

import br.ucsal.monitoria.centroacademico.model.Status;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record IesResumoDto(Long id, String sigla, String nome, Status status) {
}
