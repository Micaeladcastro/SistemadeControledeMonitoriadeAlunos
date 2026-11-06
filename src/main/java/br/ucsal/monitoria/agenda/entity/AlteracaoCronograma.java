package br.ucsal.monitoria.agenda.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Cancelamento de uma aula prevista ou reposicao de aula (RF08). */
@Entity
@Table(name = "agenda_alteracao")
@Getter
@Setter
@NoArgsConstructor
public class AlteracaoCronograma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "disciplina_id")
    private DisciplinaEstudante disciplina;

    @Enumerated(EnumType.STRING)
    private TipoAlteracao tipo;

    private LocalDate data;
    private LocalTime horaInicio;
    private LocalTime horaFim;
    private String motivo;

    private LocalDateTime dataCadastro = LocalDateTime.now();
}
