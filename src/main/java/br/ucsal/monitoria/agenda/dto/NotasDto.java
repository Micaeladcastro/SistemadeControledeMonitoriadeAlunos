package br.ucsal.monitoria.agenda.dto;

import br.ucsal.monitoria.agenda.regras.CalculadoraNotas;

import java.util.List;

public final class NotasDto {

    private NotasDto() {
    }

    /** RF17: notas registradas e resultado da disciplina. */
    public record Desempenho(Long disciplinaId, String disciplina, CalculadoraNotas.Resumo resultado,
                             List<AtividadeDto.Response> avaliacoes) {
    }
}
