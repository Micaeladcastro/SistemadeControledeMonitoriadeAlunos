package br.ucsal.monitoria.agenda.regras;

import br.ucsal.monitoria.agenda.entity.ContagemFrequencia;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Calculos de frequencia (RF10, RF11, RF12, RN02, RN03, RN04).
 *
 * <ul>
 *   <li><b>Unidade de contagem</b> (RN04): em {@code POR_HORA_AULA}, cada aula vale
 *       {@code round(duracao da aula / duracao da hora-aula)} (minimo 1); em {@code POR_AULA}, cada aula vale 1.</li>
 *   <li><b>Total da disciplina</b> (RN03): carga horaria convertida para a unidade de contagem.
 *       Em {@code POR_HORA_AULA}: {@code CH x 60 / duracao da hora-aula}. Em {@code POR_AULA}:
 *       {@code CH x 60 / duracao media das aulas da semana} (arredondado para cima).</li>
 *   <li><b>Limite de faltas</b> (RN03): {@code floor(total x (100 - frequencia minima) / 100)}.</li>
 *   <li><b>Percentual de frequencia</b> (RF10/RN02): sobre as aulas realizadas com registro de presenca ou falta,
 *       ignorando aulas canceladas e dias sem aula. Sem registros, a frequencia e 100%.</li>
 * </ul>
 */
public final class CalculadoraFrequencia {

    private CalculadoraFrequencia() {
    }

    public enum SituacaoFrequencia {
        REGULAR, PROXIMO_DO_LIMITE, LIMITE_ATINGIDO, LIMITE_EXCEDIDO
    }

    public record Parametros(int cargaHoraria, BigDecimal frequenciaMinima, ContagemFrequencia contagem,
                             int duracaoHoraAula, long duracaoMediaAulaMinutos) {
    }

    public record Resumo(
            ContagemFrequencia unidade,
            int aulasPrevistas,
            int aulasRealizadas,
            int aulasRegistradas,
            int aulasSemRegistro,
            int presencas,
            int faltas,
            int totalUnidades,
            int unidadesRegistradas,
            int unidadesFalta,
            int limiteFaltas,
            int faltasRestantes,
            BigDecimal percentualFrequencia,
            BigDecimal frequenciaMinima,
            SituacaoFrequencia situacao) {
    }

    /** Valor de uma aula na unidade de contagem (RN04). */
    public static int unidadesDaAula(long duracaoMinutos, ContagemFrequencia contagem, int duracaoHoraAula) {
        if (contagem == ContagemFrequencia.POR_AULA) {
            return 1;
        }
        return (int) Math.max(1, Math.round((double) duracaoMinutos / duracaoHoraAula));
    }

    /** Total da disciplina na unidade de contagem, a partir da carga horaria (RN03/RN04). */
    public static int totalUnidades(Parametros p) {
        long minutos = p.cargaHoraria() * 60L;
        if (p.contagem() == ContagemFrequencia.POR_AULA) {
            long media = p.duracaoMediaAulaMinutos() > 0 ? p.duracaoMediaAulaMinutos() : p.duracaoHoraAula();
            return (int) Math.ceil((double) minutos / media);
        }
        return (int) (minutos / p.duracaoHoraAula());
    }

    /** Quantidade maxima de faltas permitidas (RN03). */
    public static int limiteFaltas(Parametros p) {
        BigDecimal ausenciaPermitida = BigDecimal.valueOf(100).subtract(p.frequenciaMinima());
        return BigDecimal.valueOf(totalUnidades(p)).multiply(ausenciaPermitida)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR).intValue();
    }

    /** RF12: alerta quando restar ate 25% do limite (no minimo 1 falta). */
    public static SituacaoFrequencia situacao(int faltas, int limite) {
        if (faltas > limite) {
            return SituacaoFrequencia.LIMITE_EXCEDIDO;
        }
        if (faltas == limite && faltas > 0) {
            return SituacaoFrequencia.LIMITE_ATINGIDO;
        }
        int margem = Math.max(1, (int) Math.ceil(limite * 0.25));
        return limite - faltas <= margem ? SituacaoFrequencia.PROXIMO_DO_LIMITE : SituacaoFrequencia.REGULAR;
    }

    /**
     * @param aulas      cronograma completo da disciplina (ver {@link Cronograma#gerarCompleto})
     * @param registros  presenca (true) ou falta (false) por aula
     */
    public static Resumo calcular(Parametros p, List<Aula> aulas, Map<Aula.ChaveAula, Boolean> registros, LocalDate hoje) {
        int previstas = 0, realizadas = 0, registradas = 0, presencas = 0, faltas = 0;
        int unidadesRegistradas = 0, unidadesFalta = 0;
        for (Aula aula : aulas) {
            if (!aula.contaParaFrequencia()) {
                continue; // RN02
            }
            previstas++;
            if (!aula.realizadaAte(hoje)) {
                continue;
            }
            realizadas++;
            Boolean presente = registros.get(aula.chave());
            if (presente == null) {
                continue;
            }
            int unidades = unidadesDaAula(aula.duracaoMinutos(), p.contagem(), p.duracaoHoraAula());
            registradas++;
            unidadesRegistradas += unidades;
            if (presente) {
                presencas++;
            } else {
                faltas++;
                unidadesFalta += unidades;
            }
        }
        int limite = limiteFaltas(p);
        BigDecimal percentual = unidadesRegistradas == 0 ? BigDecimal.valueOf(100).setScale(2)
                : BigDecimal.valueOf((long) (unidadesRegistradas - unidadesFalta) * 100)
                .divide(BigDecimal.valueOf(unidadesRegistradas), 2, RoundingMode.HALF_UP);
        return new Resumo(p.contagem(), previstas, realizadas, registradas, realizadas - registradas, presencas, faltas,
                totalUnidades(p), unidadesRegistradas, unidadesFalta, limite, Math.max(0, limite - unidadesFalta),
                percentual, p.frequenciaMinima(), situacao(unidadesFalta, limite));
    }
}
