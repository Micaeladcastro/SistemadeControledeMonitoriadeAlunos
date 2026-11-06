package br.ucsal.monitoria.agenda.entity;

import br.ucsal.monitoria.entity.Usuario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Feriado, recesso ou dia sem aula (RF06). Vale para todas as disciplinas do estudante. */
@Entity
@Table(name = "agenda_dia_sem_aula")
@Getter
@Setter
@NoArgsConstructor
public class DiaSemAula {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    private TipoDiaSemAula tipo;

    private String descricao;
    private LocalDate dataInicio;
    private LocalDate dataFim;

    public boolean abrange(LocalDate data) {
        return !data.isBefore(dataInicio) && !data.isAfter(dataFim);
    }
}
