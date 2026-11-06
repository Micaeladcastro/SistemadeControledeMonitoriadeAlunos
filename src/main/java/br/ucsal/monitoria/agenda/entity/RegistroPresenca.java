package br.ucsal.monitoria.agenda.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Presenca ou falta do estudante em uma aula (RF09). A aula e identificada por data + hora de inicio. */
@Entity
@Table(name = "agenda_presenca")
@Getter
@Setter
@NoArgsConstructor
public class RegistroPresenca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "disciplina_id")
    private DisciplinaEstudante disciplina;

    private LocalDate data;
    private LocalTime horaInicio;
    private boolean presente;
    private LocalDateTime dataRegistro = LocalDateTime.now();
}
