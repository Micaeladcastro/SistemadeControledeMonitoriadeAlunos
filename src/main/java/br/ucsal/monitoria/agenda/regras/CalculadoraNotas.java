package br.ucsal.monitoria.agenda.regras;

import br.ucsal.monitoria.exception.RegraNegocioException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Acompanhamento de notas (RF16, RF17, RN05). A media da disciplina e a media ponderada (pelo peso)
 * das avaliacoes que ja tem nota.
 */
public final class CalculadoraNotas {

    private CalculadoraNotas() {
    }

    public enum SituacaoNotas {
        SEM_NOTAS, ACIMA_DA_MEDIA, ABAIXO_DA_MEDIA
    }

    public record Item(BigDecimal peso, BigDecimal nota) {
    }

    public record Resumo(BigDecimal media, BigDecimal notaMaxima, BigDecimal mediaAprovacao,
                         int avaliacoesComNota, int avaliacoesSemNota,
                         /* media que o estudante precisa tirar nas avaliacoes sem nota para chegar a media de aprovacao */
                         BigDecimal mediaNecessariaNasRestantes,
                         SituacaoNotas situacao) {
    }

    /** RN05: a nota precisa estar entre 0 e a nota maxima da disciplina. */
    public static void validarNota(BigDecimal nota, BigDecimal notaMaxima) {
        if (nota == null) {
            return;
        }
        if (nota.signum() < 0 || nota.compareTo(notaMaxima) > 0) {
            throw new RegraNegocioException("A nota deve estar entre 0 e " + notaMaxima.stripTrailingZeros().toPlainString()
                    + " (escala da disciplina)");
        }
        if (nota.scale() > 2 && nota.setScale(2, RoundingMode.DOWN).compareTo(nota) != 0) {
            throw new RegraNegocioException("A nota deve ter no maximo 2 casas decimais");
        }
    }

    public static Resumo calcular(BigDecimal notaMaxima, BigDecimal mediaAprovacao, List<Item> itens) {
        BigDecimal soma = BigDecimal.ZERO, pesosComNota = BigDecimal.ZERO, pesosSemNota = BigDecimal.ZERO;
        int comNota = 0, semNota = 0;
        for (Item i : itens) {
            if (i.nota() == null) {
                semNota++;
                pesosSemNota = pesosSemNota.add(i.peso());
            } else {
                comNota++;
                soma = soma.add(i.nota().multiply(i.peso()));
                pesosComNota = pesosComNota.add(i.peso());
            }
        }
        BigDecimal media = comNota == 0 ? null : soma.divide(pesosComNota, 2, RoundingMode.HALF_UP);

        BigDecimal necessaria = null;
        if (semNota > 0) {
            BigDecimal pesoTotal = pesosComNota.add(pesosSemNota);
            necessaria = mediaAprovacao.multiply(pesoTotal).subtract(soma)
                    .divide(pesosSemNota, 2, RoundingMode.HALF_UP).max(BigDecimal.ZERO.setScale(2));
        }
        SituacaoNotas situacao = media == null ? SituacaoNotas.SEM_NOTAS
                : media.compareTo(mediaAprovacao) >= 0 ? SituacaoNotas.ACIMA_DA_MEDIA : SituacaoNotas.ABAIXO_DA_MEDIA;
        return new Resumo(media, notaMaxima, mediaAprovacao, comNota, semNota, necessaria, situacao);
    }
}
