package br.ucsal.monitoria.agenda.regras;

import br.ucsal.monitoria.agenda.entity.StatusAtividade;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Alertas (RF12, RF18, RN07). Os alertas nao sao gravados: sao calculados a cada consulta a partir dos
 * registros atuais, entao refletem imediatamente qualquer alteracao de frequencia ou de prazo (RN08).
 */
public final class RegrasAlerta {

    private RegrasAlerta() {
    }

    public enum TipoAlerta {
        ATIVIDADE_ATRASADA, PRAZO_PROXIMO, FREQUENCIA_PROXIMA_DO_LIMITE, LIMITE_DE_FALTAS_ATINGIDO,
        LIMITE_DE_FALTAS_EXCEDIDO
    }

    public enum Nivel {
        INFORMATIVO, ATENCAO, CRITICO
    }

    public record AlertaCalculado(TipoAlerta tipo, Nivel nivel, String mensagem) {
    }

    /** Alerta de prazo de uma atividade, se houver. */
    public static Optional<AlertaCalculado> deAtividade(String titulo, LocalDate dataEntrega, StatusAtividade status,
                                                        LocalDate hoje, int diasAntecedencia) {
        if (status != StatusAtividade.PENDENTE) {
            return Optional.empty();
        }
        long dias = ChronoUnit.DAYS.between(hoje, dataEntrega);
        if (dias < 0) { // RN07
            return Optional.of(new AlertaCalculado(TipoAlerta.ATIVIDADE_ATRASADA, Nivel.CRITICO,
                    "\"" + titulo + "\" esta atrasada ha " + (-dias) + (dias == -1 ? " dia" : " dias")));
        }
        if (dias <= diasAntecedencia) {
            String quando = dias == 0 ? "hoje" : dias == 1 ? "amanha" : "em " + dias + " dias";
            return Optional.of(new AlertaCalculado(TipoAlerta.PRAZO_PROXIMO, dias <= 1 ? Nivel.ATENCAO : Nivel.INFORMATIVO,
                    "\"" + titulo + "\" vence " + quando));
        }
        return Optional.empty();
    }

    /** Alerta de frequencia de uma disciplina, se houver. */
    public static Optional<AlertaCalculado> deFrequencia(String disciplina, CalculadoraFrequencia.Resumo r) {
        String unidade = r.unidade() == br.ucsal.monitoria.agenda.entity.ContagemFrequencia.POR_AULA ? "aula(s)" : "hora(s)-aula";
        return switch (r.situacao()) {
            case REGULAR -> Optional.empty();
            case PROXIMO_DO_LIMITE -> Optional.of(new AlertaCalculado(TipoAlerta.FREQUENCIA_PROXIMA_DO_LIMITE, Nivel.ATENCAO,
                    disciplina + ": restam " + r.faltasRestantes() + " " + unidade + " de falta permitidas (limite "
                            + r.limiteFaltas() + ")"));
            case LIMITE_ATINGIDO -> Optional.of(new AlertaCalculado(TipoAlerta.LIMITE_DE_FALTAS_ATINGIDO, Nivel.CRITICO,
                    disciplina + ": limite de faltas atingido (" + r.unidadesFalta() + " de " + r.limiteFaltas() + " "
                            + unidade + "). Mais uma falta reprova por frequencia"));
            case LIMITE_EXCEDIDO -> Optional.of(new AlertaCalculado(TipoAlerta.LIMITE_DE_FALTAS_EXCEDIDO, Nivel.CRITICO,
                    disciplina + ": limite de faltas ultrapassado (" + r.unidadesFalta() + " de " + r.limiteFaltas() + " "
                            + unidade + ")"));
        };
    }
}
