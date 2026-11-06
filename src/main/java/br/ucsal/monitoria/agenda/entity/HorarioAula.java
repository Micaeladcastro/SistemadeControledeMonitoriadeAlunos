package br.ucsal.monitoria.agenda.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;

/** Horario semanal de aula de uma disciplina (ex.: segunda, 19:00 as 20:40). */
@Entity
@Table(name = "agenda_horario")
@Getter
@Setter
@NoArgsConstructor
public class HorarioAula {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "disciplina_id")
    private DisciplinaEstudante disciplina;

    @Enumerated(EnumType.STRING)
    private DayOfWeek diaSemana;

    private LocalTime horaInicio;
    private LocalTime horaFim;

    public HorarioAula(DayOfWeek diaSemana, LocalTime horaInicio, LocalTime horaFim) {
        this.diaSemana = diaSemana;
        this.horaInicio = horaInicio;
        this.horaFim = horaFim;
    }

    public long duracaoMinutos() {
        return Duration.between(horaInicio, horaFim).toMinutes();
    }
}
