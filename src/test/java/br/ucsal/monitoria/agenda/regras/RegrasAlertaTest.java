package br.ucsal.monitoria.agenda.regras;

import br.ucsal.monitoria.agenda.entity.ContagemFrequencia;
import br.ucsal.monitoria.agenda.entity.StatusAtividade;
import br.ucsal.monitoria.agenda.regras.RegrasAlerta.Nivel;
import br.ucsal.monitoria.agenda.regras.RegrasAlerta.TipoAlerta;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class RegrasAlertaTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 10);

    @Test
    void atividadePendenteVencidaEstaAtrasada() {
        var a = RegrasAlerta.deAtividade("Lista", HOJE.minusDays(2), StatusAtividade.PENDENTE, HOJE, 3).orElseThrow();
        assertThat(a.tipo()).isEqualTo(TipoAlerta.ATIVIDADE_ATRASADA);
        assertThat(a.nivel()).isEqualTo(Nivel.CRITICO);
    }

    @Test
    void prazoProximoDentroDaAntecedencia() {
        assertThat(RegrasAlerta.deAtividade("Prova", HOJE, StatusAtividade.PENDENTE, HOJE, 3).orElseThrow().nivel())
                .isEqualTo(Nivel.ATENCAO);
        assertThat(RegrasAlerta.deAtividade("Prova", HOJE.plusDays(3), StatusAtividade.PENDENTE, HOJE, 3).orElseThrow()
                .tipo()).isEqualTo(TipoAlerta.PRAZO_PROXIMO);
        assertThat(RegrasAlerta.deAtividade("Prova", HOJE.plusDays(4), StatusAtividade.PENDENTE, HOJE, 3)).isEmpty();
    }

    @Test
    void atividadeConcluidaNaoGeraAlerta() {
        assertThat(RegrasAlerta.deAtividade("Lista", HOJE.minusDays(2), StatusAtividade.CONCLUIDA, HOJE, 3)).isEmpty();
    }

    @Test
    void alertaDeFrequenciaSegueASituacao() {
        assertThat(RegrasAlerta.deFrequencia("Calculo", resumo(CalculadoraFrequencia.SituacaoFrequencia.REGULAR))).isEmpty();
        assertThat(RegrasAlerta.deFrequencia("Calculo", resumo(CalculadoraFrequencia.SituacaoFrequencia.PROXIMO_DO_LIMITE))
                .orElseThrow().tipo()).isEqualTo(TipoAlerta.FREQUENCIA_PROXIMA_DO_LIMITE);
        assertThat(RegrasAlerta.deFrequencia("Calculo", resumo(CalculadoraFrequencia.SituacaoFrequencia.LIMITE_EXCEDIDO))
                .orElseThrow().nivel()).isEqualTo(Nivel.CRITICO);
    }

    private static CalculadoraFrequencia.Resumo resumo(CalculadoraFrequencia.SituacaoFrequencia situacao) {
        return new CalculadoraFrequencia.Resumo(ContagemFrequencia.POR_HORA_AULA, 10, 5, 5, 0, 3, 2, 24, 10, 4, 6, 2,
                BigDecimal.valueOf(60), BigDecimal.valueOf(75), situacao);
    }
}
