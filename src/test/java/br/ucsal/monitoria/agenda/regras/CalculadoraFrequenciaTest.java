package br.ucsal.monitoria.agenda.regras;

import br.ucsal.monitoria.agenda.entity.ContagemFrequencia;
import br.ucsal.monitoria.agenda.regras.CalculadoraFrequencia.SituacaoFrequencia;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CalculadoraFrequenciaTest {

    private static final BigDecimal SETENTA_E_CINCO = BigDecimal.valueOf(75);
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 10);

    private static Aula aula(int dia, Aula.SituacaoAula situacao) {
        return new Aula(LocalDate.of(2026, 11, dia), LocalTime.of(19, 0), LocalTime.of(20, 40), situacao, null);
    }

    @Test
    void limitePorHoraAulaUsaCargaHorariaEDuracaoDaHoraAula() {
        // 60h com hora-aula de 50 min = 72 h/a; 25% de ausencia = 18 h/a
        var p = new CalculadoraFrequencia.Parametros(60, SETENTA_E_CINCO, ContagemFrequencia.POR_HORA_AULA, 50, 100);
        assertThat(CalculadoraFrequencia.totalUnidades(p)).isEqualTo(72);
        assertThat(CalculadoraFrequencia.limiteFaltas(p)).isEqualTo(18);
    }

    @Test
    void limitePorAulaUsaDuracaoMediaDasAulas() {
        // 60h = 3600 min; aulas de 100 min = 36 aulas; 25% = 9 aulas
        var p = new CalculadoraFrequencia.Parametros(60, SETENTA_E_CINCO, ContagemFrequencia.POR_AULA, 50, 100);
        assertThat(CalculadoraFrequencia.totalUnidades(p)).isEqualTo(36);
        assertThat(CalculadoraFrequencia.limiteFaltas(p)).isEqualTo(9);
    }

    @Test
    void cadaAulaValeAsHorasAulaQueContem() {
        assertThat(CalculadoraFrequencia.unidadesDaAula(100, ContagemFrequencia.POR_HORA_AULA, 50)).isEqualTo(2);
        assertThat(CalculadoraFrequencia.unidadesDaAula(30, ContagemFrequencia.POR_HORA_AULA, 50)).isEqualTo(1);
        assertThat(CalculadoraFrequencia.unidadesDaAula(100, ContagemFrequencia.POR_AULA, 50)).isEqualTo(1);
    }

    @Test
    void percentualDesconsideraCanceladasDiasSemAulaEAulasFuturas() {
        var p = new CalculadoraFrequencia.Parametros(20, SETENTA_E_CINCO, ContagemFrequencia.POR_HORA_AULA, 50, 100);
        List<Aula> aulas = List.of(aula(2, Aula.SituacaoAula.NORMAL), aula(3, Aula.SituacaoAula.NORMAL),
                aula(4, Aula.SituacaoAula.CANCELADA), aula(5, Aula.SituacaoAula.SEM_AULA),
                aula(6, Aula.SituacaoAula.REPOSICAO), aula(9, Aula.SituacaoAula.NORMAL), aula(20, Aula.SituacaoAula.NORMAL));
        Map<Aula.ChaveAula, Boolean> registros = new HashMap<>();
        registros.put(aulas.get(0).chave(), false);
        registros.put(aulas.get(1).chave(), true);
        registros.put(aulas.get(2).chave(), false); // cancelada: ignorada (RN02)
        registros.put(aulas.get(4).chave(), true);

        var r = CalculadoraFrequencia.calcular(p, aulas, registros, HOJE);

        assertThat(r.aulasPrevistas()).isEqualTo(5);
        assertThat(r.aulasRealizadas()).isEqualTo(4);
        assertThat(r.aulasRegistradas()).isEqualTo(3);
        assertThat(r.aulasSemRegistro()).isEqualTo(1);
        assertThat(r.faltas()).isEqualTo(1);
        assertThat(r.unidadesFalta()).isEqualTo(2);
        assertThat(r.limiteFaltas()).isEqualTo(6);
        assertThat(r.faltasRestantes()).isEqualTo(4);
        assertThat(r.percentualFrequencia()).isEqualByComparingTo("66.67");
        assertThat(r.situacao()).isEqualTo(SituacaoFrequencia.REGULAR);
    }

    @Test
    void semRegistrosAFrequenciaE100() {
        var p = new CalculadoraFrequencia.Parametros(20, SETENTA_E_CINCO, ContagemFrequencia.POR_AULA, 50, 100);
        var r = CalculadoraFrequencia.calcular(p, List.of(aula(2, Aula.SituacaoAula.NORMAL)), Map.of(), HOJE);
        assertThat(r.percentualFrequencia()).isEqualByComparingTo("100");
        assertThat(r.faltas()).isZero();
    }

    @Test
    void situacaoAlertaPertoDoLimiteAoAtingirEAoUltrapassar() {
        assertThat(CalculadoraFrequencia.situacao(0, 12)).isEqualTo(SituacaoFrequencia.REGULAR);
        assertThat(CalculadoraFrequencia.situacao(8, 12)).isEqualTo(SituacaoFrequencia.REGULAR);
        assertThat(CalculadoraFrequencia.situacao(9, 12)).isEqualTo(SituacaoFrequencia.PROXIMO_DO_LIMITE);
        assertThat(CalculadoraFrequencia.situacao(12, 12)).isEqualTo(SituacaoFrequencia.LIMITE_ATINGIDO);
        assertThat(CalculadoraFrequencia.situacao(13, 12)).isEqualTo(SituacaoFrequencia.LIMITE_EXCEDIDO);
        assertThat(CalculadoraFrequencia.situacao(0, 0)).isEqualTo(SituacaoFrequencia.PROXIMO_DO_LIMITE);
    }
}
