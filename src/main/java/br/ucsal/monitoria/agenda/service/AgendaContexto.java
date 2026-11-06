package br.ucsal.monitoria.agenda.service;

import br.ucsal.monitoria.security.UsuarioLogado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/** Usuario dono dos dados (RNF04) e data de hoje. */
@Component
@RequiredArgsConstructor
public class AgendaContexto {

    private final UsuarioLogado usuarioLogado;
    private final Clock clock;

    public Long usuarioId() {
        return usuarioLogado.usuario().getId();
    }

    public LocalDate hoje() {
        return LocalDate.now(clock);
    }
}
