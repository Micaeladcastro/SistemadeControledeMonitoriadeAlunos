package br.ucsal.monitoria.agenda.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class AgendaConfig {

    /** Relogio usado para "hoje" (prazos, aulas realizadas). Pode ser substituido nos testes. */
    @Bean
    public Clock clock(@Value("${app.agenda.fuso:America/Bahia}") String fuso) {
        return Clock.system(ZoneId.of(fuso));
    }
}
