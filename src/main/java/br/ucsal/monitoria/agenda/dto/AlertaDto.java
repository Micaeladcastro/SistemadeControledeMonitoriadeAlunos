package br.ucsal.monitoria.agenda.dto;

import br.ucsal.monitoria.agenda.regras.RegrasAlerta;

import java.time.LocalDate;

/** RF18. atividadeId/data so vem preenchidos nos alertas de atividade. */
public record AlertaDto(RegrasAlerta.TipoAlerta tipo, RegrasAlerta.Nivel nivel, String mensagem, Long disciplinaId,
                        String disciplina, Long atividadeId, LocalDate data) {
}
