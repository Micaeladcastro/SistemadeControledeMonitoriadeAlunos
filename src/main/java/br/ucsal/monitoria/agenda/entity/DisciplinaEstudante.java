package br.ucsal.monitoria.agenda.entity;

import br.ucsal.monitoria.entity.Usuario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Disciplina cadastrada pelo proprio estudante na sua agenda (RF02/RF03). */
@Entity
@Table(name = "agenda_disciplina")
@Getter
@Setter
@NoArgsConstructor
public class DisciplinaEstudante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    private String nome;
    private String professor;

    /** Carga horaria total, em horas (RN01: maior que zero). */
    private Integer cargaHoraria;

    /** Periodo letivo da disciplina: usado para montar o cronograma de aulas. */
    private LocalDate dataInicio;
    private LocalDate dataFim;

    /** Percentual minimo de frequencia exigido pela instituicao (RN03). */
    private BigDecimal frequenciaMinima = BigDecimal.valueOf(75);

    @Enumerated(EnumType.STRING)
    private ContagemFrequencia contagemFrequencia = ContagemFrequencia.POR_HORA_AULA;

    /** Duracao da hora-aula em minutos (RN04). */
    private Integer duracaoHoraAula = 60;

    /** Escala de avaliacao da disciplina (RN05). */
    private BigDecimal notaMaxima = BigDecimal.TEN;
    private BigDecimal mediaAprovacao = BigDecimal.valueOf(6);

    @OneToMany(mappedBy = "disciplina", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("diaSemana ASC, horaInicio ASC")
    private List<HorarioAula> horarios = new ArrayList<>();

    private LocalDateTime dataCadastro = LocalDateTime.now();
}
