package br.ucsal.monitoria.agenda.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Prova, avaliacao, trabalho ou atividade academica (RF13/RF14), com nota opcional (RF16). */
@Entity
@Table(name = "agenda_atividade")
@Getter
@Setter
@NoArgsConstructor
public class Atividade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "disciplina_id")
    private DisciplinaEstudante disciplina;

    @Enumerated(EnumType.STRING)
    private TipoAtividade tipo;

    private String titulo;
    private String descricao;

    /** Data de realizacao ou prazo de entrega (RN06). */
    private LocalDate dataEntrega;

    @Enumerated(EnumType.STRING)
    private StatusAtividade status = StatusAtividade.PENDENTE;

    /** Nota obtida, na escala da disciplina (RN05). Nula enquanto nao lancada. */
    private BigDecimal nota;

    /** Peso da nota no calculo da media da disciplina. */
    private BigDecimal peso = BigDecimal.ONE;

    private LocalDateTime dataConclusao;
    private LocalDateTime dataCadastro = LocalDateTime.now();

    /** RN07: atrasada quando o prazo passou e o status continua pendente. */
    public boolean isAtrasada(LocalDate hoje) {
        return status == StatusAtividade.PENDENTE && dataEntrega.isBefore(hoje);
    }
}
