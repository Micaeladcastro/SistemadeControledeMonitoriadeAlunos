package br.ucsal.monitoria.agenda.regras;

import br.ucsal.monitoria.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CalculadoraNotasTest {

    private static final BigDecimal DEZ = BigDecimal.TEN;
    private static final BigDecimal SEIS = BigDecimal.valueOf(6);

    private static CalculadoraNotas.Item item(String peso, String nota) {
        return new CalculadoraNotas.Item(new BigDecimal(peso), nota == null ? null : new BigDecimal(nota));
    }

    @Test
    void mediaPonderadaSomenteDasAvaliacoesComNota() {
        var r = CalculadoraNotas.calcular(DEZ, SEIS, List.of(item("1", "5"), item("2", "8.5"), item("2", null)));
        assertThat(r.media()).isEqualByComparingTo("7.33");
        assertThat(r.avaliacoesComNota()).isEqualTo(2);
        assertThat(r.avaliacoesSemNota()).isEqualTo(1);
        assertThat(r.situacao()).isEqualTo(CalculadoraNotas.SituacaoNotas.ACIMA_DA_MEDIA);
        // precisa de (6 x 5 - 22) / 2 = 4 na avaliacao restante
        assertThat(r.mediaNecessariaNasRestantes()).isEqualByComparingTo("4");
    }

    @Test
    void semNotasESituacaoSemNotas() {
        var r = CalculadoraNotas.calcular(DEZ, SEIS, List.of(item("1", null)));
        assertThat(r.media()).isNull();
        assertThat(r.situacao()).isEqualTo(CalculadoraNotas.SituacaoNotas.SEM_NOTAS);
        assertThat(r.mediaNecessariaNasRestantes()).isEqualByComparingTo("6");
    }

    @Test
    void abaixoDaMedia() {
        var r = CalculadoraNotas.calcular(DEZ, SEIS, List.of(item("1", "4")));
        assertThat(r.situacao()).isEqualTo(CalculadoraNotas.SituacaoNotas.ABAIXO_DA_MEDIA);
        assertThat(r.mediaNecessariaNasRestantes()).isNull();
    }

    @Test
    void notaPrecisaRespeitarAEscalaDaDisciplina() {
        assertThatCode(() -> CalculadoraNotas.validarNota(new BigDecimal("10"), DEZ)).doesNotThrowAnyException();
        assertThatCode(() -> CalculadoraNotas.validarNota(BigDecimal.ZERO, DEZ)).doesNotThrowAnyException();
        assertThatCode(() -> CalculadoraNotas.validarNota(null, DEZ)).doesNotThrowAnyException();
        assertThatThrownBy(() -> CalculadoraNotas.validarNota(new BigDecimal("10.5"), DEZ))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> CalculadoraNotas.validarNota(new BigDecimal("-1"), DEZ))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> CalculadoraNotas.validarNota(new BigDecimal("7.555"), DEZ))
                .isInstanceOf(RegraNegocioException.class);
    }
}
