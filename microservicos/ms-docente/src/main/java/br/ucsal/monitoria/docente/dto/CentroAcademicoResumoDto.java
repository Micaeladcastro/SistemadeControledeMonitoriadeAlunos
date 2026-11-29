package br.ucsal.monitoria.docente.dto;

import br.ucsal.monitoria.docente.model.Status;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Parte da resposta do ms-centro-academico (GET /api/centros-academicos/{id}) que interessa a este servico. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CentroAcademicoResumoDto(Long id, String sigla, Long iesId, String iesSigla, Status status) {
}
